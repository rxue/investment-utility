package io.github.rxue.investmentutility.v2.marketquote.yahoofinance.quotesummary;

import io.github.rxue.investmentutility.v2.fx.FxRateFetcher;
import io.github.rxue.investmentutility.v2.fx.ecb.EcbFxRateFetcher;
import io.github.rxue.investmentutility.v2.marketquote.QuoteMetric;
import io.github.rxue.investmentutility.v2.marketquote.QuotePrice;
import io.github.rxue.investmentutility.v2.marketquote.SingleSecurityQuoteFetcher;
import io.github.rxue.investmentutility.v2.util.DailyValue;
import io.github.rxue.investmentutility.v2.util.Result;
import io.github.rxue.investmentutility.v2.vo.FormattedNumber;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.http.HttpClient;
import java.time.LocalDate;
import java.util.*;

import static java.util.stream.Collectors.toSet;


public class YahooSingleSecurityQuoteFetcher implements SingleSecurityQuoteFetcher {
    private final V10QuoteSummaryFetcher quoteSummaryFetcher;
    private final ObjectMapper objectMapper;
    private final FxRateFetcher fxRateFetcher;
    private YahooSingleSecurityQuoteFetcher(V10QuoteSummaryFetcher quoteSummaryFetcher, FxRateFetcher fxRateFetcher, ObjectMapper objectMapper) {
        this.quoteSummaryFetcher = quoteSummaryFetcher;
        this.fxRateFetcher = fxRateFetcher;
        this.objectMapper = objectMapper;
    }
    YahooSingleSecurityQuoteFetcher(HttpClient httpClient, ObjectMapper objectMapper) {
        this(new V10QuoteSummaryFetcher(httpClient),
                new EcbFxRateFetcher(httpClient, objectMapper),
                objectMapper);
    }
    public YahooSingleSecurityQuoteFetcher(HttpClient httpClient) {
        this(httpClient, new ObjectMapper());
    }

    @Override
    public Result<SequencedMap<QuoteMetric,Comparable<?>>> fetch(String securityId, SequencedSet<QuoteMetric> quoteMetrics) {
        Set<String> modules = quoteMetrics.stream()
                .map(YahooSingleSecurityQuoteFetcher::getModule)
                .collect(toSet());
        Result<String> quoteSummary = quoteSummaryFetcher.fetch(securityId, modules);
        return switch(quoteSummary) {
            case Result.Success<String>(String jsonString) -> {
                SequencedMap<QuoteMetric, Comparable<?>> valueByMetric = null;
                try {
                    valueByMetric = to(jsonString, quoteMetrics);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    yield new Result.TechnicalError<>("Task canceled", e);
                }
                yield new Result.Success<>(valueByMetric);
            }
            case Result.ResponseError r -> r;
            case Result.TechnicalError e -> e;
        };
    }
    private static String getModule(QuoteMetric metric) {
        return switch (metric) {
            case REGULAR_MARKET_PRICE,
                 REGULAR_MARKET_CHANGE_PERCENT,
                 REGULAR_MARKET_PRICE_IN_EURO -> "price";
            };
    }
    private SequencedMap<QuoteMetric,Comparable<?>> to(String jsonString, SequencedSet<QuoteMetric> quoteMetrics) throws InterruptedException {
        JsonNode root = objectMapper.readTree(jsonString);
        SequencedMap<QuoteMetric,Comparable<?>> result = new LinkedHashMap<>();
        QuotePrice regularMarketPrice = null;
        for (QuoteMetric metric : quoteMetrics) {
            final String priceModulePath = "/quoteSummary/result/0/price";
            Comparable<?> value = switch (metric) {
                case REGULAR_MARKET_PRICE -> regularMarketPrice = getRegularMarketPrice(root);
                case REGULAR_MARKET_CHANGE_PERCENT -> {
                    JsonNode regularMarketChangePercentNode = root.at(priceModulePath + "/regularMarketChangePercent");
                    double rawValue = regularMarketChangePercentNode.path("raw").doubleValue();
                    String fmt = regularMarketChangePercentNode.path("fmt").asString();
                    yield new FormattedNumber(rawValue, fmt);
                }
                case REGULAR_MARKET_PRICE_IN_EURO -> {
                    if (regularMarketPrice == null) {
                        regularMarketPrice = getRegularMarketPrice(root);
                    }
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
    private static QuotePrice getRegularMarketPrice(JsonNode root) {
        final String priceModulePath = "/quoteSummary/result/0/price";
        JsonNode priceNode = root.at(priceModulePath + "/regularMarketPrice");
        double rawValue = priceNode.path("raw").doubleValue();
        String fmt = priceNode.path("fmt").asString();
        JsonNode currency = root.at(priceModulePath + "/currency");
        FormattedNumber priceValue = new FormattedNumber(rawValue, fmt);
        return new QuotePrice(priceValue, currency.asString());
    }

}
