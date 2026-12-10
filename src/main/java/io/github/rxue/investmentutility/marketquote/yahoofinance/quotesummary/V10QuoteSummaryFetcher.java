package io.github.rxue.investmentutility.marketquote.yahoofinance.quotesummary;

import io.github.rxue.investmentutility.util.Failure;
import io.github.rxue.investmentutility.util.Failure.ResponseError;
import io.github.rxue.investmentutility.util.Failure.TechnicalError;
import io.github.rxue.investmentutility.util.Result;
import io.github.rxue.investmentutility.vo.FormattedNumber;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.util.*;

import static java.util.stream.Collectors.toSet;


class V10QuoteSummaryFetcher {
    private static final int OK = 200;
    private static final String QUOTE_PATH = "/quoteSummary/result/0/";
    private final SummaryRequestSender summaryRequestSender;
    private final ObjectMapper objectMapper;
    V10QuoteSummaryFetcher(SummaryRequestSender summaryRequestSender, ObjectMapper objectMapper) {
        this.summaryRequestSender = summaryRequestSender;
        this.objectMapper = objectMapper;
    }
    V10QuoteSummaryFetcher(HttpClient httpClient, ObjectMapper objectMapper) {
        this(new SummaryRequestSender(httpClient), objectMapper);
    }

    /**
     * Fetches the given metrics of a security from Yahoo's v10 quoteSummary endpoint, in one request covering the
     * modules the metrics belong to.
     *
     * NOTE that the primary reason for returning Result is that returned JSON might be erratic and throwing an exception might make the implementation more complex
     *
     * @param securityId the Yahoo symbol of the security, e.g. "NOKIA.HE"
     * @param quoteMetrics the metrics to fetch
     * @return one of
     * <ul>
     *     <li>a {@link Result.Success} holding an unmodifiable map from each requested metric to its value: a
     *     {@link String} for {@link YahooQuoteMetric#CURRENCY} and {@link YahooQuoteMetric#LONG_NAME}, a
     *     {@link FormattedNumber} for {@link YahooQuoteMetric#REGULAR_MARKET_PRICE} and
     *     {@link YahooQuoteMetric#REGULAR_MARKET_CHANGE_PERCENT}</li>
     *     <li>a {@link ResponseError} with the status code and Yahoo's error description if Yahoo answers with a json
     * </ul>
     */
    Result<Map<YahooQuoteMetric,Comparable<?>>> fetch(String securityId, Set<YahooQuoteMetric> quoteMetrics) {
        Set<String> modules = quoteMetrics.stream()
                .map(YahooQuoteMetric::module)
                .collect(toSet());
        HttpResponse<String> response = null;
        try {
            response = summaryRequestSender.send(securityId, modules);
        } catch (IOException e) {
            return new Failure.TechnicalError<>("Network fails when fetching quote from Yahoo Finance", e);
        } catch (InterruptedException e) {
            return new Failure.TechnicalError<>("Task aborted when fetching quote from Yahoo Finance", e);
        }
        QuoteSummaryJsonParser jsonParser = new QuoteSummaryJsonParser(objectMapper, response.body());
        if (response.statusCode() != OK)
            return new ResponseError<>(response.statusCode(), jsonParser.getError());
        return new Result.Success<>(jsonParser.getMetricValues(quoteMetrics));
    }

    private static class QuoteSummaryJsonParser {
        private final JsonNode root;
        public QuoteSummaryJsonParser(ObjectMapper objectMapper, String quoteSummaryJsonString) {
            this.root = objectMapper.readTree(quoteSummaryJsonString);
        }

        Map<YahooQuoteMetric,Comparable<?>> getMetricValues(Set<YahooQuoteMetric> quoteMetrics) {
            Map<YahooQuoteMetric,Comparable<?>> result = new HashMap<>();
            for (YahooQuoteMetric metric : quoteMetrics) {
                result.put(metric, getMetricValue(metric));
            }
            return Collections.unmodifiableMap(result);
        }

        /**
         * Make each program do one thing well
         *
         * @param quoteMetric
         * @return
         */
        private Comparable<?> getMetricValue(YahooQuoteMetric quoteMetric) {
            final String priceModulePath = QUOTE_PATH + "price/";
            return switch(quoteMetric) {
                case CURRENCY -> root.at(priceModulePath + "currency").asString();
                case LONG_NAME -> root.at(priceModulePath + "longName").asString();
                case REGULAR_MARKET_PRICE -> getFormattedNumber(root.at(priceModulePath + "regularMarketPrice"));
                case REGULAR_MARKET_CHANGE_PERCENT -> getFormattedNumber(root.at(priceModulePath + "regularMarketChangePercent"));
            };
        }

        /**
         * @param formattedNumberNode a node such as {"raw": 28.85, "fmt": "28.85"}
         * @return the number in the node, or null if the node has no raw number, e.g. when it is missing or, as Yahoo
         * gives for a value it does not have, {}
         */
        private FormattedNumber getFormattedNumber(JsonNode formattedNumberNode) {
            JsonNode raw = formattedNumberNode.path("raw");
            return new FormattedNumber(raw.doubleValue(), formattedNumberNode.path("fmt").asString());
        }
        String getError() {
            JsonNode description = root.at("/quoteSummary/error/description");
            return description.asString();
        }
    }


}
