package io.github.rxue.investmentutility.v2.marketquote.yahoofinance.quotesummary;

import io.github.rxue.investmentutility.v2.marketquote.QuoteMetric;
import io.github.rxue.investmentutility.v2.marketquote.QuotePrice;
import io.github.rxue.investmentutility.v2.marketquote.SingleSecurityQuoteFetcher;
import io.github.rxue.investmentutility.v2.util.Result;
import io.github.rxue.investmentutility.v2.vo.FormattedNumber;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;
import java.util.*;

import static java.util.stream.Collectors.toSet;


public class YahooSingleSecurityQuoteFetcher implements SingleSecurityQuoteFetcher {
    private final V10QuoteSummaryFetcher quoteSummaryFetcher;
    private final ObjectMapper objectMapper;
    YahooSingleSecurityQuoteFetcher(V10QuoteSummaryFetcher quoteSummaryFetcher, ObjectMapper objectMapper) {
        this.quoteSummaryFetcher = quoteSummaryFetcher;
        this.objectMapper = objectMapper;
    }
    public YahooSingleSecurityQuoteFetcher(HttpClient httpClient, ObjectMapper objectMapper) {
        this(new V10QuoteSummaryFetcher(httpClient), objectMapper);
    }

    @Override
    public Result<SequencedMap<QuoteMetric,Comparable<?>>> fetch(String securityId, SequencedSet<QuoteMetric> quoteMetrics) {
        Set<String> modules = quoteMetrics.stream()
                .map(YahooSingleSecurityQuoteFetcher::getModule)
                .collect(toSet());
        Result<String> quoteSummary = quoteSummaryFetcher.fetch(securityId, modules);
        return switch(quoteSummary) {
            case Result.Success<String>(String jsonString) -> {
                yield new Result.Success<>(to(jsonString, quoteMetrics));
            }
            case Result.ResponseError r -> r;
            case Result.TechnicalError e -> e;
        };
    }
    private static String getModule(QuoteMetric metric) {
        return switch (metric) {
            case REGULAR_MARKET_PRICE,
                 REGULAR_MARKET_CHANGE_PERCENT -> "price";
            };
    }
    private SequencedMap<QuoteMetric,Comparable<?>> to(String jsonString, SequencedSet<QuoteMetric> quoteMetrics) {
        JsonNode root = objectMapper.readTree(jsonString);
        SequencedMap<QuoteMetric,Comparable<?>> result = new LinkedHashMap<>();
        for (QuoteMetric metric : quoteMetrics) {
            result.put(metric, parse(root, metric));
        }
        return Collections.unmodifiableSequencedMap(result);
    }
    private static Comparable<?> parse(JsonNode root, QuoteMetric metric) {
        final String priceModulePath = "/quoteSummary/result/0/price";
        return switch(metric) {
            case REGULAR_MARKET_PRICE -> {
                JsonNode regularMarketPrice = root.at(priceModulePath + "/regularMarketPrice");
                double rawValue = regularMarketPrice.path("raw").doubleValue();
                String fmt = regularMarketPrice.path("fmt").asString();
                JsonNode currency = root.at(priceModulePath + "/currency");
                FormattedNumber priceValue = new FormattedNumber(rawValue, fmt);
                yield new QuotePrice(priceValue, currency.asString());
            }
            case REGULAR_MARKET_CHANGE_PERCENT -> {
                JsonNode regularMarketPrice = root.at(priceModulePath + "/regularMarketChangePercent");
                double rawValue = regularMarketPrice.path("raw").doubleValue();
                String fmt = regularMarketPrice.path("fmt").asString();
                yield new FormattedNumber(rawValue, fmt);
            }
        };
    }
}
