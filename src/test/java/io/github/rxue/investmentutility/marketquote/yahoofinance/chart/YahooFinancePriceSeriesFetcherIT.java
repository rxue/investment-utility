package io.github.rxue.investmentutility.marketquote.yahoofinance.chart;

import io.github.rxue.investmentutility.marketquote.DailyPriceSeries;
import io.github.rxue.investmentutility.vo.DailyDouble;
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
            new YahooPriceSeriesFetcher(new Query1V8PriceChartFetcher(httpClient, objectMapper));

    @Test
    void fetchClosePrices_2_trading_days() {
        // Friday 2.1.2026 and Monday 5.1.2026, the weekend in between has no close
        InclusiveDateRange dateRange = new InclusiveDateRange(LocalDate.of(2026, 1, 2), LocalDate.of(2026, 1, 6));
        DailyPriceSeries series = fetcher.fetchClosePrices("PFE", dateRange);
        Iterator<DailyDouble> seriesIterator = series.iterator();
        DailyDouble firstValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026,1,2), firstValue.date(), "Friday");
        assertEquals(25.1800, firstValue.value(), DELTA);
        DailyDouble secondValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026,1,3), secondValue.date(), "Saturday");
        assertEquals(25.1800, secondValue.value(), DELTA);
        DailyDouble thirdValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026,1,4), thirdValue.date(), "Sunday");
        assertEquals(25.1800, thirdValue.value(), DELTA);
        DailyDouble fourthValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026,1,5), fourthValue.date(), "Monday");
        assertEquals(25.1700, fourthValue.value(), DELTA);
        DailyDouble fifthValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026,1,6), fifthValue.date(), "Tuesday");
        assertEquals(25.4300, fifthValue.value(), DELTA);
        assertFalse(seriesIterator.hasNext());
    }

    @Test
    void fetchClosePrices_first_trading_day_holiday() {
        // Friday 2.1.2026 and Monday 5.1.2026, the weekend in between has no close
        InclusiveDateRange dateRange = new InclusiveDateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 2));
        DailyPriceSeries series = fetcher.fetchClosePrices("PFE", dateRange);
        Iterator<DailyDouble> seriesIterator = series.iterator();
        DailyDouble firstValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026,1,1), firstValue.date());
        assertEquals(24.90, firstValue.value(), DELTA);
        DailyDouble secondValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026,1,2), secondValue.date());
        assertEquals(25.1800, secondValue.value(), DELTA);
        assertFalse(seriesIterator.hasNext());
    }

    @Test
    void fetchClosePrices_end_date_is_weekend() {
        // Friday 2.1.2026 and Monday 5.1.2026, the weekend in between has no close
        InclusiveDateRange dateRange = new InclusiveDateRange(LocalDate.of(2026, 1, 2), LocalDate.of(2026, 1, 3));
        DailyPriceSeries series = fetcher.fetchClosePrices("PFE", dateRange);
        Iterator<DailyDouble> seriesIterator = series.iterator();
        DailyDouble firstValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026,1,2), firstValue.date(), "Friday");
        assertEquals(25.1800, firstValue.value(), DELTA);
        DailyDouble secondValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026,1,3), secondValue.date(), "Saturday");
        assertFalse(seriesIterator.hasNext());
    }

}
