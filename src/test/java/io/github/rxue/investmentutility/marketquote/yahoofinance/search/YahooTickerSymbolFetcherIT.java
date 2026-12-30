package io.github.rxue.investmentutility.marketquote.yahoofinance.search;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.SequencedSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class YahooTickerSymbolFetcherIT {
    private final HttpClient httpClient = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final YahooTickerSymbolFetcher fetcher = new YahooTickerSymbolFetcher(httpClient, new ObjectMapper());

    @Test
    void fetch_multiple_isin_codes_first_one_unknown() {
        SequencedSet<String> isinCodes = new LinkedHashSet<>(List.of("US0000000000","FI0009000681"));
        // Map.of does not allow null values
        Map<String,String> expected = new HashMap<>();
        expected.put("US0000000000", null);
        expected.put("FI0009000681", "NOKIA.HE");
        assertEquals(expected, fetcher.fetch(isinCodes));
    }
}
