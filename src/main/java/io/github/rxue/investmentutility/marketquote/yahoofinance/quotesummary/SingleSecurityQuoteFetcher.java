package io.github.rxue.investmentutility.marketquote.yahoofinance.quotesummary;

import io.github.rxue.investmentutility.fx.FxRateFetcher;
import io.github.rxue.investmentutility.fx.ecb.EcbFxRateFetcher;
import io.github.rxue.investmentutility.marketquote.QuoteMetric;
import io.github.rxue.investmentutility.marketquote.YahooCurrency;
import io.github.rxue.investmentutility.util.Util;
import io.github.rxue.investmentutility.vo.Money;
import io.github.rxue.investmentutility.util.Failure;
import io.github.rxue.investmentutility.util.Result;
import io.github.rxue.investmentutility.vo.FormattedNumber;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.http.HttpClient;
import java.time.LocalDate;
import java.util.*;

import static io.github.rxue.investmentutility.util.Util.EURO;

class SingleSecurityQuoteFetcher {
    private final V10QuoteSummaryFetcher quoteSummaryFetcher;
    private final SequencedSet<QuoteMetric> quoteMetrics;
    private final Set<YahooQuoteMetric> yahooQuoteMetrics;
    private final FxRateFetcher fxRateFetcher;
    private Map<String,Double> fxRateCache;
    SingleSecurityQuoteFetcher(HttpClient httpClient, int requestTimeoutSeconds, ObjectMapper objectMapper,
                               SequencedSet<QuoteMetric> quoteMetrics,
                               Map<String,Double> fxRateCache) {
        this.quoteSummaryFetcher = new V10QuoteSummaryFetcher(httpClient, requestTimeoutSeconds, objectMapper);
        this.quoteMetrics = quoteMetrics;
        this.yahooQuoteMetrics = getYahooQuoteMetric(quoteMetrics);
        this.fxRateFetcher = new EcbFxRateFetcher(httpClient,objectMapper);
        this.fxRateCache = fxRateCache;
    }
    /**
     * @return on success a row whose first column is the given security id, followed by one value per metric in the
     * order of the metrics given to the constructor, {@code null} where Yahoo has no value
     */
    Result<Comparable<?>[]> fetch(String securityId) {
        Result<Map<YahooQuoteMetric,Comparable<?>>> yahooMetricValuesResult = quoteSummaryFetcher.fetch(securityId, yahooQuoteMetrics);
        return switch(yahooMetricValuesResult) {
            case Failure.ResponseError(int statusCode, String description) -> new Failure.ResponseError(statusCode, description);
            case Failure.TechnicalError(String description, Throwable cause) -> new Failure.TechnicalError(description, cause);
            case Result.Success<Map<YahooQuoteMetric, Comparable<?>>>(Map<YahooQuoteMetric, Comparable<?>> yahooMetricValues) -> {
                try {
                    yield new Result.Success<>(getValueRow(securityId, yahooMetricValues));
                } catch (IOException e) {
                    yield new Failure.TechnicalError("Network fails when fetching fx rate", e);
                } catch (InterruptedException e) {
                    yield new Failure.TechnicalError("Task aborted when fetching fx rate", e);
                }

            }
        };
    }
    private Comparable<?>[] getValueRow(String security, Map<YahooQuoteMetric,Comparable<?>> yahooMetricValues) throws IOException,InterruptedException {
        Comparable<?>[] row = new Comparable<?>[quoteMetrics.size() + 1];
        row[0] = security;
        int columnIndex = 1;
        for (QuoteMetric quoteMetric : quoteMetrics) {
            Comparable<?> value = switch (quoteMetric) {
                case LONG_NAME -> yahooMetricValues.get(YahooQuoteMetric.LONG_NAME);
                case REGULAR_MARKET_PRICE -> getQuotePrice(yahooMetricValues);
                case REGULAR_MARKET_CHANGE_PERCENT -> yahooMetricValues.get(YahooQuoteMetric.REGULAR_MARKET_CHANGE_PERCENT);
                case REGULAR_MARKET_PRICE_IN_EURO -> {
                    Money money = getQuotePrice(yahooMetricValues);
                    FormattedNumber priceValue = money.formattedNumber();
                    final String yahooCurrency = money.currency();
                    final String currency = YahooCurrency.majorCurrency(yahooCurrency);
                    final double price = YahooCurrency.toMajorUnits(priceValue.rawValue(), yahooCurrency);
                    if (EURO.equals(currency)) {
                        yield FormattedNumber.ofMoney(price);
                    }
                    Double fxRate = getFxRateFromEuroTo(currency);
                    double valueInEuro = price / fxRate;
                    yield FormattedNumber.ofMoney(valueInEuro);
                }
            };
            row[columnIndex++] = value;
        }
        return row;
    }

    /**
     * Gets the latest ECB rate from euro to the given currency, from the cache if a previous call already fetched it,
     * otherwise from ECB; a fetched rate is added to the cache
     *
     * @param currency the quote currency, e.g. "USD"
     * @return the number of units of the currency one euro buys
     * @throws IOException if ECB cannot be reached
     * @throws InterruptedException if the fetch is interrupted
     */
    private Double getFxRateFromEuroTo(String currency) throws IOException, InterruptedException {
        Double cachedRate = fxRateCache.get(currency);
        if (cachedRate != null) {
            return cachedRate;
        }
        Double rate = fxRateFetcher.fetchRateFromEuroTo(currency, LocalDate.now()).value();
        fxRateCache.put(currency, rate);
        return rate;
    }
    private static Money getQuotePrice(Map<YahooQuoteMetric,Comparable<?>> yahooMetricValues) {
        FormattedNumber value = (FormattedNumber) yahooMetricValues.get(YahooQuoteMetric.REGULAR_MARKET_PRICE);
        String currency = (String) yahooMetricValues.get(YahooQuoteMetric.CURRENCY);
        return new Money(value, currency);
    }
    
    private static Set<YahooQuoteMetric> getYahooQuoteMetric(SequencedSet<QuoteMetric> quoteMetrics) {
        Set<YahooQuoteMetric> result = new HashSet<>();
        for (QuoteMetric quoteMetric : quoteMetrics) {
            switch (quoteMetric) {
                case LONG_NAME -> result.add(YahooQuoteMetric.LONG_NAME);
                case REGULAR_MARKET_CHANGE_PERCENT -> result.add(YahooQuoteMetric.REGULAR_MARKET_CHANGE_PERCENT);
                case REGULAR_MARKET_PRICE,
                     REGULAR_MARKET_PRICE_IN_EURO -> {
                    result.add(YahooQuoteMetric.REGULAR_MARKET_PRICE);
                    result.add(YahooQuoteMetric.CURRENCY);
                }
            }
        }
        return result;
    }
}
