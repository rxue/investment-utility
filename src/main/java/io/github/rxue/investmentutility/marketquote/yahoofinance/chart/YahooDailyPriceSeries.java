package io.github.rxue.investmentutility.marketquote.yahoofinance.chart;

import io.github.rxue.investmentutility.marketquote.DailyPriceSeries;
import io.github.rxue.investmentutility.vo.DailyDouble;
import io.github.rxue.investmentutility.vo.InclusiveDateRange;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Iterator;

final class YahooDailyPriceSeries implements DailyPriceSeries {
    private final InclusiveDateRange dateRange;
    private final String currency;
    private final long[] utcTimestamps;
    private final double[] values;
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
    public Iterator<DailyDouble> iterator() {
        return new Iterator<>() {
            private LocalDate currentDate = dateRange.from();
            private int valueIndex = 0;

            @Override
            public boolean hasNext() {
                return !currentDate.isAfter(dateRange.to());
            }

            @Override
            public DailyDouble next() {
                valueIndex = moveIndex();
                DailyDouble result = new DailyDouble(currentDate, values[valueIndex]);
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
}
