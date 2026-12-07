package io.github.rxue.investmentutility.marketquote.yahoofinance;

import io.github.rxue.investmentutility.v2.fx.FxRateFetcher;
import io.github.rxue.investmentutility.v2.fx.ecb.EcbFxRateFetcher;
import io.github.rxue.investmentutility.marketquote.QuoteMetric;
import io.github.rxue.investmentutility.marketquote.QuoteFetcher;
import io.github.rxue.investmentutility.v2.util.DailyValue;
import io.github.rxue.investmentutility.v2.util.ErrorResult;
import io.github.rxue.investmentutility.v2.util.Result;
import io.github.rxue.investmentutility.vo.NumberWithFormat;
import io.github.rxue.investmentutility.vo.QuotePrice;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.util.*;

public class YahooFinanceQuoteFetcher implements QuoteFetcher {
    private final V10QuoteSummaryFetcher v10QuoteSummaryFetcher;
    private final FxRateFetcher fxRateFetcher;
    private final String reportCurrency;
    public YahooFinanceQuoteFetcher(String reportCurrency) {
        this(newHttpClient(), reportCurrency);
    }
    public static HttpClient newHttpClient() {
        return HttpClient.newBuilder()
                .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }
    public YahooFinanceQuoteFetcher(HttpClient httpClient, String reportCurrency) {
        this(new V10QuoteSummaryFetcher(httpClient), new EcbFxRateFetcher(httpClient), reportCurrency);
    }
    YahooFinanceQuoteFetcher(V10QuoteSummaryFetcher v10QuoteSummaryFetcher, FxRateFetcher fxRateFetcher, String reportCurrency) {
        this.v10QuoteSummaryFetcher = v10QuoteSummaryFetcher;
        this.fxRateFetcher = fxRateFetcher;
        this.reportCurrency = reportCurrency;
    }

    @Override
    public SequencedMap<QuoteMetric,Comparable<?>> fetch(String securityId, SequencedSet<QuoteMetric> quoteMetrics) {
        Map<YahooMetric,Object> yahooMetricValues = null;
        try {
            yahooMetricValues = v10QuoteSummaryFetcher.fetch(securityId, allNeededYahooMetrics(quoteMetrics));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new LinkedHashMap<>(Map.of());
        } catch(IOException e) {
            throw new UncheckedIOException(e);
        }
        SequencedMap<QuoteMetric,Comparable<?>> resultValues = new LinkedHashMap<>();
        for (QuoteMetric quoteMetric : quoteMetrics) {
            resultValues.put(quoteMetric, getQuoteMetricValue(quoteMetric, yahooMetricValues));
        }
        return Collections.unmodifiableSequencedMap(resultValues);
    }

    private Comparable<?> getQuoteMetricValue(QuoteMetric quoteMetric, Map<YahooMetric,Object> yahooMetricValues) {
        final String currency = (String) yahooMetricValues.get(YahooMetric.CURRENCY);
        return switch(quoteMetric) {
            case COMPANY_NAME -> (String) yahooMetricValues.get(YahooMetric.LONG_NAME);
            case REGULAR_MARKET_PRICE -> {
                BigDecimal priceValue = ((NumberWithFormat) yahooMetricValues.get(YahooMetric.REGULAR_MARKET_PRICE)).value();
                yield new QuotePrice(priceValue, currency);
            }
            case REGULAR_MARKET_CHANGE_PERCENT -> (NumberWithFormat) yahooMetricValues.get(YahooMetric.REGULAR_MARKET_CHANGE_PERCENT);
            case TRAILING_PE -> (NumberWithFormat) yahooMetricValues.get(YahooMetric.TRAILING_PE);
            case DIVIDEND_YIELD -> (NumberWithFormat) yahooMetricValues.get(YahooMetric.DIVIDEND_YIELD);
            case DIVIDEND_PAYOUT_RATIO -> (NumberWithFormat) yahooMetricValues.get(YahooMetric.DIVIDEND_PAYOUT_RATIO);
            case REGULAR_MARKET_PRICE_IN_REPORT_CURRENCY -> {
                BigDecimal priceValue = ((NumberWithFormat) yahooMetricValues.get(YahooMetric.REGULAR_MARKET_PRICE)).value();
                if (!Objects.equals(currency, reportCurrency)) {
                    Result<DailyValue<Double>> fxRateResult = fxRateFetcher.fetchRateFromEuroTo(currency, LocalDate.now());
                    yield switch(fxRateResult) {
                        case Result.Success(DailyValue<Double> dailyValue) -> new QuotePrice(priceValue.divide(BigDecimal.valueOf(dailyValue.value()), 4, RoundingMode.HALF_EVEN), reportCurrency);
                        case ErrorResult.ResponseErrorResult f -> null;
                        case ErrorResult.TechnicalErrorResult t -> null;
                    };
                } else yield new QuotePrice(priceValue, reportCurrency);
            }
        };
    }

    private static Set<YahooMetric> allNeededYahooMetrics(Set<QuoteMetric> quoteMetrics) {
        Set<YahooMetric> result = new HashSet<>();
        for (QuoteMetric quoteMetric : quoteMetrics) {
            switch(quoteMetric) {
                case COMPANY_NAME -> result.add(YahooMetric.LONG_NAME);
                case REGULAR_MARKET_PRICE, REGULAR_MARKET_PRICE_IN_REPORT_CURRENCY -> {
                    result.add(YahooMetric.REGULAR_MARKET_PRICE);
                    result.add(YahooMetric.CURRENCY);
                }
                case REGULAR_MARKET_CHANGE_PERCENT -> result.add(YahooMetric.REGULAR_MARKET_CHANGE_PERCENT);
                case TRAILING_PE -> result.add(YahooMetric.TRAILING_PE);
                case DIVIDEND_YIELD -> result.add(YahooMetric.DIVIDEND_YIELD);
                case DIVIDEND_PAYOUT_RATIO -> result.add(YahooMetric.DIVIDEND_PAYOUT_RATIO);
            }
        }
        return Collections.unmodifiableSet(result);
    }
}
