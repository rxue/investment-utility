package io.github.rxue.investmentutility.marketquote.yahoofinance.quotesummary;

import io.github.rxue.investmentutility.util.Failure;
import io.github.rxue.investmentutility.util.Result;
import io.github.rxue.investmentutility.vo.FormattedNumber;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static io.github.rxue.investmentutility.marketquote.yahoofinance.quotesummary.YahooQuoteMetric.*;
import static org.junit.jupiter.api.Assertions.*;

class V10QuoteSummaryFetcherIT {
    private final CookieManager cookieManager = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    private final HttpClient httpClient = HttpClient.newBuilder()
            .cookieHandler(cookieManager)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final V10QuoteSummaryFetcher fetcher =
            new V10QuoteSummaryFetcher(httpClient, new ObjectMapper());

    @Test
    void fetch_us_stock() {
        Set<YahooQuoteMetric> quoteMetrics = EnumSet.of(LONG_NAME, REGULAR_MARKET_PRICE, REGULAR_MARKET_CHANGE_PERCENT);

        Result<Map<YahooQuoteMetric, Comparable<?>>> result = fetcher.fetch("PFE", quoteMetrics);

        Map<YahooQuoteMetric, Comparable<?>> values = switch (result) {
            case Result.Success<Map<YahooQuoteMetric, Comparable<?>>>(Map<YahooQuoteMetric, Comparable<?>> value) -> value;
            default -> fail("expected a success but got " + result);
        };
        // exactly the requested metrics come back
        assertEquals(quoteMetrics, values.keySet());
        assertEquals("Pfizer Inc.", values.get(LONG_NAME));

        // live figures: only their shape can be checked, such as {"raw": 28.85, "fmt": "28.85"}
        FormattedNumber regularMarketPrice = (FormattedNumber) values.get(REGULAR_MARKET_PRICE);
        assertTrue(regularMarketPrice.rawValue() > 0, "non-positive price: " + regularMarketPrice);
        assertEquals(regularMarketPrice.rawValue(), Double.parseDouble(regularMarketPrice.formatted().replace(",", "")), .005,
                "fmt does not match raw: " + regularMarketPrice);

        // a fraction, such as {"raw": 0.018714715, "fmt": "1.87%"}; it may be zero or negative
        FormattedNumber regularMarketChangePercent = (FormattedNumber) values.get(REGULAR_MARKET_CHANGE_PERCENT);
        String changePercentFmt = regularMarketChangePercent.formatted();
        assertTrue(changePercentFmt.endsWith("%"), "fmt is not a percentage: " + regularMarketChangePercent);
        assertEquals(regularMarketChangePercent.rawValue() * 100,
                Double.parseDouble(changePercentFmt.substring(0, changePercentFmt.length() - 1)), .005,
                "fmt does not match raw: " + regularMarketChangePercent);
    }

    @Test
    void fetch_nonexisting_stock() {
        Set<YahooQuoteMetric> quoteMetrics = EnumSet.of(REGULAR_MARKET_PRICE);

        Result<Map<YahooQuoteMetric, Comparable<?>>> result = fetcher.fetch("PFEXXXXXX", quoteMetrics);

        switch (result) {
            case Result.Success<Map<YahooQuoteMetric, Comparable<?>>>(Map<YahooQuoteMetric, Comparable<?>> value) ->
                    fail("Not expected to get any value" + value);
            case Failure<Map<YahooQuoteMetric, Comparable<?>>> failure -> {
                assertNotNull(failure);
            }
        }
    }
}
