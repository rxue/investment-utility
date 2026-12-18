package io.github.rxue.investmentutility.marketquote.yahoofinance.chart;

import io.github.rxue.investmentutility.marketquote.DailyPriceSeries;
import io.github.rxue.investmentutility.vo.DailyValue;
import io.github.rxue.investmentutility.vo.InclusiveDateRange;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Iterator;

final class YahooDailyPriceSeries implements DailyPriceSeries {
    private final InclusiveDateRange dateRange;
    private final String currency;
    private final long[] utcTimestamps;
    private final double[] values;
    private int index;
    public YahooDailyPriceSeries(InclusiveDateRange dateRange,
                                 String currency,
                                 long[] utcTimestamps,
                                 double[] values) {
        this.dateRange = dateRange;
        this.currency = currency;
        this.utcTimestamps = utcTimestamps;
        this.values = values;
    }

    @Override
    public String currency() {
        return currency;
    }


    @Override
    public Iterator<DailyValue> iterator() {
        return new Iterator<>() {
            private LocalDate currentDate = dateRange.from();
            private int valueIndex = 0;

            @Override
            public boolean hasNext() {
                return !currentDate.isAfter(dateRange.to());
            }

            @Override
            public DailyValue next() {
                valueIndex = moveIndex();
                DailyValue result = new DailyValue(currentDate, values[valueIndex]);
                currentDate = currentDate.plusDays(1);
                return result;
            }

            private int moveIndex() {
                long currentDateEpochSecond = currentDate.atStartOfDay(ZoneOffset.UTC).toEpochSecond();
                int i;
                for (i = valueIndex; i < utcTimestamps.length; i++) {
                    //case: current date is 2026-01-02 and timestamps[i] is 2026-01-02 14:30:00
                    if (utcTimestamps[i] > currentDateEpochSecond && utcTimestamps[i] - currentDateEpochSecond < 60 * 60 * 24) {
                        return i;
                    } else if (utcTimestamps[i] > currentDateEpochSecond) {
                        return i - 1;
                    }
                }
                return i - 1;
            }
        };
    }

    /**
     * Gets the close of the given date, or the latest close before it if there is no trading on that date.
     * The instance variable index is kept as a cursor between calls, so that lookups of nearby dates
     * (e.g. ascending or descending one by one) need to move it only a few steps.
     *
     * @param date the date within the date range
     * @return the close with the actual date of it, which is before the given date if there is no trading on that date
     * @throws IllegalArgumentException if the date is outside the date range
     * @throws IllegalStateException if there is no close on or before the date
     */
    @Override
    public DailyValue get(LocalDate date) {
        if (!dateRange.contains(date))
            throw new IllegalArgumentException();
        while (index > 0 && tradingDate(index).isAfter(date))
            index--;
        while (index < utcTimestamps.length - 1 && !tradingDate(index + 1).isAfter(date))
            index++;
        if (tradingDate(index).isAfter(date))
            throw new IllegalStateException();
        return new DailyValue(tradingDate(index), values[index]);
    }

    private LocalDate tradingDate(int i) {
        return Instant.ofEpochSecond(utcTimestamps[i]).atZone(ZoneOffset.UTC).toLocalDate();
    }
}
