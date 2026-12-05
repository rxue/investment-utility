package io.github.rxue.investmentutility.v2.marketquote.yahoofinance.quotesummary;

import io.github.rxue.investmentutility.v2.marketquote.QuoteMetric;
import io.github.rxue.investmentutility.v2.marketquote.QuotePrice;
import io.github.rxue.investmentutility.v2.marketquote.SingleSecurityQuoteFetcher;
import io.github.rxue.investmentutility.v2.util.Result;
import io.github.rxue.investmentutility.v2.vo.FormattedNumber;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.SequencedMap;
import java.util.SequencedSet;

import static io.github.rxue.investmentutility.v2.marketquote.QuoteMetric.REGULAR_MARKET_CHANGE_PERCENT;
import static io.github.rxue.investmentutility.v2.marketquote.QuoteMetric.REGULAR_MARKET_PRICE;
import static org.junit.jupiter.api.Assertions.*;

class YahooSingleSecurityQuoteFetcherIT {
    private final CookieManager cookieManager = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    private final HttpClient httpClient = HttpClient.newBuilder()
            .cookieHandler(cookieManager)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final SingleSecurityQuoteFetcher fetcher =
            new YahooSingleSecurityQuoteFetcher(new V10QuoteSummaryFetcher(httpClient), new ObjectMapper());

    @Test
    void fetch_regularMarketPrice_and_regularMarketChangePercent() {
        SequencedSet<QuoteMetric> quoteMetrics =
                new LinkedHashSet<>(List.of(REGULAR_MARKET_PRICE, REGULAR_MARKET_CHANGE_PERCENT));

        Result<SequencedMap<QuoteMetric, Comparable<?>>> result = fetcher.fetch("PFE", quoteMetrics);

        SequencedMap<QuoteMetric, Comparable<?>> values = switch (result) {
            case Result.Success<SequencedMap<QuoteMetric, Comparable<?>>>(SequencedMap<QuoteMetric, Comparable<?>> value) -> value;
            default -> fail("expected a success but got " + result);
        };
        // the metrics come back in the requested order
        assertEquals(List.copyOf(quoteMetrics), List.copyOf(values.sequencedKeySet()));

        // live figures: only their shape can be checked, such as {"raw": 28.85, "fmt": "28.85"}
        QuotePrice quotePrice = (QuotePrice) values.get(REGULAR_MARKET_PRICE);
        assertEquals("USD", quotePrice.currency());
        FormattedNumber regularMarketPrice = quotePrice.formattedNumber();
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
}
