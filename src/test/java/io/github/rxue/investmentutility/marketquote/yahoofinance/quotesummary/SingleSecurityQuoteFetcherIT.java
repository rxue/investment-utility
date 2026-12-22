package io.github.rxue.investmentutility.marketquote.yahoofinance.quotesummary;

import io.github.rxue.investmentutility.marketquote.QuoteMetric;
import io.github.rxue.investmentutility.vo.Money;
import io.github.rxue.investmentutility.util.Result;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SingleSecurityQuoteFetcherIT {
    private final HttpClient httpClient = HttpClient.newBuilder()
            .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Test
    void fetch_regular_market_price() {
        SingleSecurityQuoteFetcher fetcher = new SingleSecurityQuoteFetcher(httpClient, 10, new ObjectMapper(),
                new LinkedHashSet<>(List.of(QuoteMetric.REGULAR_MARKET_PRICE)), new HashMap<>());

        Result<Comparable<?>[]> result = fetcher.fetch("PFE");

        Comparable<?>[] row = switch (result) {
            case Result.Success<Comparable<?>[]>(Comparable<?>[] value) -> value;
            default -> fail("expected a success but got " + result);
        };
        // the security id, then one value per metric
        assertEquals(2, row.length);
        assertEquals("PFE", row[0]);
        // a live price: only its currency and sign can be checked
        Money price = (Money) row[1];
        assertEquals("USD", price.currency());
        assertTrue(price.formattedNumber().rawValue() > 0, "non-positive price: " + price);
    }
}
