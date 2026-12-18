package io.github.rxue.investmentutility.marketquote.yahoofinance.chart;

import io.github.rxue.investmentutility.marketquote.DailyPriceSeries;
import io.github.rxue.investmentutility.vo.DailyValue;
import io.github.rxue.investmentutility.vo.InclusiveDateRange;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Same cases as {@link YahooFinancePriceSeriesFetcherIT}, with the PFE closes given in place of a Yahoo response.
 */
public class YahooDailyPriceSeriesTest {

    @Test
    void iterator_2_trading_days() {
        // Friday 2.1.2026 and Monday 5.1.2026, the weekend in between has no close
        InclusiveDateRange dateRange = new InclusiveDateRange(LocalDate.of(2026, 1, 2), LocalDate.of(2026, 1, 6));
        long[] timestamps = {
                marketOpen(LocalDate.of(2025, 12, 31)),
                marketOpen(LocalDate.of(2026, 1, 2)),
                marketOpen(LocalDate.of(2026, 1, 5)),
                marketOpen(LocalDate.of(2026, 1, 6))
        };
        double[] closes = {24.90, 25.18, 25.17, 25.43};
        DailyPriceSeries series = new YahooDailyPriceSeries(dateRange, "USD", timestamps, closes);
        Iterator<DailyValue> seriesIterator = series.iterator();
        DailyValue firstValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026, 1, 2), firstValue.date(), "Friday");
        assertEquals(25.18, firstValue.value());
        DailyValue secondValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026, 1, 3), secondValue.date(), "Saturday");
        assertEquals(25.18, secondValue.value());
        DailyValue thirdValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026, 1, 4), thirdValue.date(), "Sunday");
        assertEquals(25.18, thirdValue.value());
        DailyValue fourthValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026, 1, 5), fourthValue.date(), "Monday");
        assertEquals(25.17, fourthValue.value());
        DailyValue fifthValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026, 1, 6), fifthValue.date(), "Tuesday");
        assertEquals(25.43, fifthValue.value());
        assertFalse(seriesIterator.hasNext());
    }

    @Test
    void get_2_trading_days() {
        // Friday 2.1.2026 and Monday 5.1.2026, the weekend in between has no close
        InclusiveDateRange dateRange = new InclusiveDateRange(LocalDate.of(2026, 1, 2), LocalDate.of(2026, 1, 6));
        long[] timestamps = {
                marketOpen(LocalDate.of(2025, 12, 31)),
                marketOpen(LocalDate.of(2026, 1, 2)),
                marketOpen(LocalDate.of(2026, 1, 5)),
                marketOpen(LocalDate.of(2026, 1, 6))
        };
        double[] closes = {24.90, 25.18, 25.17, 25.43};
        DailyPriceSeries series = new YahooDailyPriceSeries(dateRange, "USD", timestamps, closes);
        // ascending
        assertEquals(new DailyValue(LocalDate.of(2026, 1, 2), 25.18), series.get(LocalDate.of(2026, 1, 2)), "Friday");
        assertEquals(new DailyValue(LocalDate.of(2026, 1, 2), 25.18), series.get(LocalDate.of(2026, 1, 3)), "Saturday");
        assertEquals(new DailyValue(LocalDate.of(2026, 1, 2), 25.18), series.get(LocalDate.of(2026, 1, 4)), "Sunday");
        assertEquals(new DailyValue(LocalDate.of(2026, 1, 5), 25.17), series.get(LocalDate.of(2026, 1, 5)), "Monday");
        assertEquals(new DailyValue(LocalDate.of(2026, 1, 6), 25.43), series.get(LocalDate.of(2026, 1, 6)), "Tuesday");
        // descending, the index moves backward
        assertEquals(new DailyValue(LocalDate.of(2026, 1, 2), 25.18), series.get(LocalDate.of(2026, 1, 4)), "Sunday");
        assertEquals(new DailyValue(LocalDate.of(2026, 1, 2), 25.18), series.get(LocalDate.of(2026, 1, 2)), "Friday");
        // out of range, 31.12.2025 has a close but is before the range
        assertThrows(IllegalArgumentException.class, () -> series.get(LocalDate.of(2025, 12, 31)));
        assertThrows(IllegalArgumentException.class, () -> series.get(LocalDate.of(2026, 1, 7)));
    }

    @Test
    void iterator_first_trading_day_holiday() {
        // Thursday 1.1.2026 is a holiday, the close of Wednesday 31.12.2025 is carried forward
        InclusiveDateRange dateRange = new InclusiveDateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 2));
        long[] timestamps = {
                marketOpen(LocalDate.of(2025, 12, 31)),
                marketOpen(LocalDate.of(2026, 1, 2))
        };
        double[] closes = {24.90, 25.18};
        DailyPriceSeries series = new YahooDailyPriceSeries(dateRange, "USD", timestamps, closes);
        Iterator<DailyValue> seriesIterator = series.iterator();
        DailyValue firstValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026, 1, 1), firstValue.date());
        assertEquals(24.90, firstValue.value());
        DailyValue secondValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026, 1, 2), secondValue.date());
        assertEquals(25.18, secondValue.value());
        assertFalse(seriesIterator.hasNext());
    }

    @Test
    void iterator_end_date_is_weekend() {
        // no timestamp after Friday 2.1.2026, its close is carried forward to Saturday
        InclusiveDateRange dateRange = new InclusiveDateRange(LocalDate.of(2026, 1, 2), LocalDate.of(2026, 1, 3));
        long[] timestamps = {
                marketOpen(LocalDate.of(2025, 12, 31)),
                marketOpen(LocalDate.of(2026, 1, 2))
        };
        double[] closes = {24.90, 25.18};
        DailyPriceSeries series = new YahooDailyPriceSeries(dateRange, "USD", timestamps, closes);
        Iterator<DailyValue> seriesIterator = series.iterator();
        DailyValue firstValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026, 1, 2), firstValue.date(), "Friday");
        assertEquals(25.18, firstValue.value());
        DailyValue secondValue = seriesIterator.next();
        assertEquals(LocalDate.of(2026, 1, 3), secondValue.date(), "Saturday");
        assertEquals(25.18, secondValue.value());
        assertFalse(seriesIterator.hasNext());
    }

    /**
     * @return epoch second of the New York market open in winter, 9:30 EST, as in the timestamps of Yahoo
     */
    private static long marketOpen(LocalDate date) {
        return date.toEpochSecond(LocalTime.of(14, 30), ZoneOffset.UTC);
    }
}
