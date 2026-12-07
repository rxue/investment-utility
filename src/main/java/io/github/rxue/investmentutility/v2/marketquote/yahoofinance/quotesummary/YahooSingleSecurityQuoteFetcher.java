package io.github.rxue.investmentutility.v2.marketquote.yahoofinance.quotesummary;

import io.github.rxue.investmentutility.v2.fx.FxRateFetcher;
import io.github.rxue.investmentutility.v2.fx.ecb.EcbFxRateFetcher;
import io.github.rxue.investmentutility.v2.marketquote.QuoteMetric;
import io.github.rxue.investmentutility.v2.marketquote.QuotePrice;
import io.github.rxue.investmentutility.v2.util.DailyValue;
import io.github.rxue.investmentutility.v2.util.Failure;
import io.github.rxue.investmentutility.v2.util.Failure.TechnicalError;
import io.github.rxue.investmentutility.v2.util.Result;
import io.github.rxue.investmentutility.v2.vo.FormattedNumber;
import io.github.rxue.investmentutility.v2.vo.MetricValues;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.http.HttpClient;
import java.time.LocalDate;
import java.util.*;

import static java.util.stream.Collectors.toSet;


class YahooSingleSecurityQuoteFetcher {
    private final V10QuoteSummaryFetcher quoteSummaryFetcher;
    private final ObjectMapper objectMapper;
    private final FxRateFetcher fxRateFetcher;
    YahooSingleSecurityQuoteFetcher(V10QuoteSummaryFetcher quoteSummaryFetcher, FxRateFetcher fxRateFetcher, ObjectMapper objectMapper) {
        this.quoteSummaryFetcher = quoteSummaryFetcher;
        this.fxRateFetcher = fxRateFetcher;
        this.objectMapper = objectMapper;
    }
    YahooSingleSecurityQuoteFetcher(HttpClient httpClient, ObjectMapper objectMapper) {
        this(new V10QuoteSummaryFetcher(httpClient),
                new EcbFxRateFetcher(httpClient, objectMapper),
                objectMapper);
    }
    YahooSingleSecurityQuoteFetcher(HttpClient httpClient) {
        this(httpClient, new ObjectMapper());
    }

    Result<MetricValues> fetch(String securityId, SequencedSet<QuoteMetric> quoteMetrics) {
        Set<String> modules = quoteMetrics.stream()
                .map(YahooSingleSecurityQuoteFetcher::getModule)
                .collect(toSet());
        Result<String> quoteSummary = quoteSummaryFetcher.fetch(securityId, modules);
        return switch(quoteSummary) {
            case Result.Success<String>(String jsonString) -> {
                final JsonNode root = objectMapper.readTree(jsonString);
                try {
                    MetricValues metricValues = new MetricValues.Builder()
                            .addAll(getResult(root,quoteMetrics))
                            .build();
                    yield new Result.Success<>(metricValues);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    yield new TechnicalError<>("Task aborted during fx rate fetch",e);
                }
            }
            case Failure.ResponseError r -> r;
            case Failure.TechnicalError e -> e;
        };
    }
    private static String getModule(QuoteMetric metric) {
        return switch (metric) {
            case LONG_NAME,
                 REGULAR_MARKET_PRICE,
                 REGULAR_MARKET_CHANGE_PERCENT,
                 REGULAR_MARKET_PRICE_IN_EURO -> "price";
        };
    }
    private SequencedMap<QuoteMetric,Comparable<?>> getResult(JsonNode root, SequencedSet<QuoteMetric> quoteMetrics) throws InterruptedException {
        SequencedMap<QuoteMetric,Comparable<?>> result = new LinkedHashMap<>();
        QuotePrice regularMarketPrice = null;
        QuoteSummaryJsonParser jsonParser = new QuoteSummaryJsonParser(root);
        for (QuoteMetric metric : quoteMetrics) {
            Comparable<?> value = switch (metric) {
                case LONG_NAME,
                     REGULAR_MARKET_CHANGE_PERCENT -> jsonParser.getMetricValue(metric);
                case REGULAR_MARKET_PRICE -> regularMarketPrice = (QuotePrice) jsonParser.getMetricValue(metric);
                case REGULAR_MARKET_PRICE_IN_EURO -> {
                    if (regularMarketPrice == null) {
                        regularMarketPrice = (QuotePrice) jsonParser.getMetricValue(QuoteMetric.REGULAR_MARKET_PRICE);
                    }
                    if ("EUR".equals(regularMarketPrice.currency()))
                        yield regularMarketPrice.formattedNumber();
                    DailyValue<Double> fxRate;
                    try {
                        fxRate = fxRateFetcher.fetchRateFromEuroToOrThrow(regularMarketPrice.currency(), LocalDate.now());
                    } catch (IOException e) {
                        yield null;
                    }
                    double rounded = Math.round(regularMarketPrice.formattedNumber().rawValue() / fxRate.value() * 100) / 100.0;
                    yield new FormattedNumber(rounded, String.format(Locale.US, "%.2f", rounded));
                }
            };
            result.put(metric, value);
        }
        return Collections.unmodifiableSequencedMap(result);
    }
    private static class QuoteSummaryJsonParser {
        private final JsonNode root;
        public QuoteSummaryJsonParser(JsonNode root) {
            this.root = root;
        }

        /**
         * Make each program do one thing well
         *
         * @param quoteMetric
         * @return
         */
        Comparable<?> getMetricValue(QuoteMetric quoteMetric) {
            final String priceModulePath = "/quoteSummary/result/0/price";
            switch(quoteMetric) {
                case REGULAR_MARKET_PRICE:
                    return getRegularMarketPrice();
                case LONG_NAME:
                    JsonNode longNameNode = root.at(priceModulePath + "/longName");
                    return longNameNode.asString();
                case REGULAR_MARKET_CHANGE_PERCENT:
                    JsonNode regularMarketChangePercentNode = root.at(priceModulePath + "/regularMarketChangePercent");
                    double rawValue = regularMarketChangePercentNode.path("raw").doubleValue();
                    String fmt = regularMarketChangePercentNode.path("fmt").asString();
                    return new FormattedNumber(rawValue, fmt);
                default:
                    throw new IllegalStateException();
            }
        }
        private QuotePrice getRegularMarketPrice() {
            final String priceModulePath = "/quoteSummary/result/0/price";
            JsonNode priceNode = root.at(priceModulePath + "/regularMarketPrice");
            double rawValue = priceNode.path("raw").doubleValue();
            String fmt = priceNode.path("fmt").asString();
            JsonNode currency = root.at(priceModulePath + "/currency");
            FormattedNumber priceValue = new FormattedNumber(rawValue, fmt);
            return new QuotePrice(priceValue, currency.asString());
        }
    }


}
