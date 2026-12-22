package io.github.rxue.investmentutility.marketquote.yahoofinance.chart;

import io.github.rxue.investmentutility.util.JsonContentConverter;
import io.github.rxue.investmentutility.util.RequestSender;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.DoubleNode;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.stream.DoubleStream;
import java.util.stream.LongStream;

class Query1V8PriceChartFetcher {
    private static final String URL_PREFIX = "https://query1.finance.yahoo.com/v8/finance/chart/";

    private final RequestSender requestSender;
    private final ChartDataConverter chartDataConverter;
    public Query1V8PriceChartFetcher(HttpClient httpClient, int requestTimeoutSeconds, ObjectMapper objectMapper) {
        this.requestSender = new RequestSender(httpClient, requestTimeoutSeconds);
        this.chartDataConverter = new ChartDataConverter(objectMapper);
    }

    /**
     * @param period1
     * @param period2
     * @return the daily timestamps and close prices, oldest first; the close of a day without trades is null
     */
    Chart fetchDaily(String yahooTickerSymbol, long period1, long period2) throws InterruptedException, IOException {
        URI uri = URI.create(URL_PREFIX + URLEncoder.encode(yahooTickerSymbol, StandardCharsets.UTF_8)
                + "?period1=" + period1 + "&period2=" + period2 + "&interval=1d");
        HttpResponse<String> response = requestSender.send(uri);
        return chartDataConverter.to(response.body());
    }

    private static class ChartDataConverter implements JsonContentConverter<Chart> {
        private final ObjectMapper objectMapper;
        ChartDataConverter(ObjectMapper objectMapper) {
            this.objectMapper = objectMapper;
        }

        @Override
        public Chart to(String jsonContent) {
            JsonNode chart = objectMapper.readTree(jsonContent).path("chart");
            JsonNode error = chart.path("error");
            if (!error.isMissingNode() && !error.isNull()) {
                String code = error.path("code").asString();
                String description = error.path("description").asString();
                return new Chart(null, new Chart.Error(code, description));
            }
            return new Chart(toResult(chart.path("result").path(0)), null);
        }
        private Chart.Result toResult(JsonNode result) {
            JsonNode meta = result.path("meta");
            // epoch seconds of each trading session's open, at the same index as its close
            // closes arrive as doubles such as 342.3699951171875; priceHint is the number of decimals the price is quoted with
            //int scale = meta.path("priceHint").asInt(2);

            JsonNode indicators = result.path("indicators");
            JsonNode closeNodes = indicators.path("quote").path(0).path("close");
            JsonNode timestamp = result.path("timestamp");
            DoubleStream.Builder closePriceStreamBuilder = DoubleStream.builder();
            LongStream.Builder timestampStreamBuilder = LongStream.builder();
            for (int i = 0; i < closeNodes.size(); i++) {
                JsonNode close = closeNodes.path(i);
                // the close is null for a day without trades; it is kept as null so that it stays aligned with its timestamp
                if (close instanceof DoubleNode d) {
                    closePriceStreamBuilder.add(d.doubleValue());
                    timestampStreamBuilder.add(timestamp.path(i).asLong());
                }
            }
            return new Chart.Result(new Chart.Meta(meta.path("currency").asString(), meta.path("regularMarketTime").asLong()),
                    timestampStreamBuilder.build().toArray(),
                    new Chart.Indicators(new Chart.Quote(closePriceStreamBuilder.build().toArray()),
                            parseAdjustedClosePrices(indicators.path("adjclose"))));
        }
        /**
         * @param adjCloses the {@code indicators.adjclose} node, shaped {@code [ { "adjclose": [ ... ] } ] }
         * @return the split- and dividend-adjusted closes at full precision, null for a day without trades so that
         * they stay aligned with their timestamps; empty if the response has no adjusted closes
         */
        private static double[] parseAdjustedClosePrices(JsonNode adjCloses) {
            JsonNode adjCloseNodes = adjCloses.path(0).path("adjclose");
            DoubleStream.Builder adjustedClosePriceStreamBuilder = DoubleStream.builder();
            for (int i = 0; i < adjCloseNodes.size(); i++) {
                JsonNode adjClose = adjCloseNodes.path(i);
                if (adjClose instanceof DoubleNode d)
                    adjustedClosePriceStreamBuilder.add(d.doubleValue());
            }
            return adjustedClosePriceStreamBuilder.build().toArray();
        }
    }
}
