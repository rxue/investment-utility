package io.github.rxue.investmentutility.marketquote.yahoofinance.chart;

import io.github.rxue.investmentutility.marketquote.DailyPriceSeries;
import io.github.rxue.investmentutility.vo.DailyValue;
import io.github.rxue.investmentutility.vo.InclusiveDateRange;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.*;

class YahooFinancePriceSeriesFetcherIT {
    // Yahoo computes adjusted closes in float32, the last digits vary between requests
    private static final double DELTA = .00001d;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final YahooPriceSeriesFetcher fetcher =
            new YahooPriceSeriesFetcher(new Query1V8PriceChartFetcher(httpClient, 15, objectMapper));

    @Test
    void fetchClosePrices_2_trading_days() {
        // Friday 2.1.2026 and Monday 5.1.2026, the weekend in between has no close
        InclusiveDateRange dateRange = new InclusiveDateRange(LocalDate.of(2026, 1, 2), LocalDate.of(2026, 1, 2));
        DailyPriceSeries series = fetcher.fetchClosePrices("PFE", dateRange);
        Iterator<DailyValue> seriesIterator = series.iterator();
        DailyValue firstValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026,1,2), firstValue.date(), "Friday");
        assertEquals(25.1800, firstValue.value(), DELTA);
        assertFalse(seriesIterator.hasNext());
    }
    @Test
    void fetchClosePrices_of_novo_nordisk() {
        // Yahoo has a timestamp for Monday 23.3.2026 but its close is null
        final LocalDate start = LocalDate.of(2026, 3, 23);
        final LocalDate today = LocalDate.now();
        DailyPriceSeries series = fetcher.fetchClosePrices("NOVO-B.CO", new InclusiveDateRange(start, today));
        assertEquals("DKK", series.currency());
        Iterator<DailyValue> seriesIterator = series.iterator();
        // the null close is skipped, the close of Friday 20.3.2026 is carried forward
        assertDailyValue(LocalDate.of(2026, 3, 23), 237.45, seriesIterator.next());
        assertDailyValue(LocalDate.of(2026, 3, 24), 238.0, seriesIterator.next());
        assertDailyValue(LocalDate.of(2026, 3, 25), 235.8, seriesIterator.next());
        assertDailyValue(LocalDate.of(2026, 3, 26), 238.45, seriesIterator.next());
        LocalDate expectedDate = LocalDate.of(2026, 3, 27);
        while (seriesIterator.hasNext()) {
            DailyValue dailyValue = seriesIterator.next();
            assertEquals(expectedDate, dailyValue.date());
            assertTrue(dailyValue.value() > 0, "close on " + dailyValue.date());
            expectedDate = expectedDate.plusDays(1);
        }
        assertEquals(today.plusDays(1), expectedDate, "series ends today");
    }

    private static void assertDailyValue(LocalDate expectedDate, double expectedValue, DailyValue actual) {
        assertEquals(expectedDate, actual.date());
        assertEquals(expectedValue, actual.value(), DELTA);
    }

}
