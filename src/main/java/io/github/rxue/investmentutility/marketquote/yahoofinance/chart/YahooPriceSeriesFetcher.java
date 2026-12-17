package io.github.rxue.investmentutility.marketquote.yahoofinance.chart;

import io.github.rxue.investmentutility.marketquote.PriceSeriesFetcher;
import io.github.rxue.investmentutility.marketquote.DailyPriceSeries;
import io.github.rxue.investmentutility.util.Failure.TechnicalError;
import io.github.rxue.investmentutility.util.Result;
import io.github.rxue.investmentutility.util.Util;
import io.github.rxue.investmentutility.vo.DailyDouble;
import io.github.rxue.investmentutility.vo.DailyValueSeries;
import io.github.rxue.investmentutility.vo.InclusiveDateRange;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.http.HttpClient;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Iterator;
import java.util.function.Function;

public class YahooPriceSeriesFetcher implements PriceSeriesFetcher {
    private final Query1V8PriceChartFetcher chartFetcher;

    YahooPriceSeriesFetcher(Query1V8PriceChartFetcher chartFetcher) {
        this.chartFetcher = chartFetcher;
    }

    public YahooPriceSeriesFetcher(HttpClient httpClient, ObjectMapper objectMapper) {
        this(new Query1V8PriceChartFetcher(httpClient, objectMapper));
    }


    private <T> Result<T> fetchDaily(String tickerSymbol, InclusiveDateRange inclusiveDateRange, Function<Chart.Result, T> pricesParser) {
        final Instant start = inclusiveDateRange.from().atStartOfDay(ZoneOffset.UTC).toInstant();
        final Instant end = inclusiveDateRange.to().plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        try {
            Chart chartData = chartFetcher.fetchDaily(tickerSymbol, start.getEpochSecond(), end.getEpochSecond());
            return new Result.Success<>(pricesParser.apply(chartData.result()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new TechnicalError("Fetch interrupted", e);
        } catch (IOException e) {
            return new TechnicalError("Network connection problem", e);
        }
    }

    @Override
    public Result<DailyPriceSeries<Double>> fetchAdjustedClosePrices(String tickerSymbol, InclusiveDateRange inclusiveDateRange) {
        Function<Chart.Result, DailyPriceSeries<Double>> adjustedClosePricesParser = result -> {
            long[] timestamps = result.timestamp();
            Double[] adjustedCloses = Arrays.stream(result.indicator().adjClose())
                    .boxed()
                    .toArray(Double[]::new);
            return new YahooDailyPriceSeries<>(result.meta().currency(), timestamps, adjustedCloses);
        };
        return fetchDaily(tickerSymbol, inclusiveDateRange, adjustedClosePricesParser);
    }

    @Override
    public Result<DailyPriceSeries<Long>> fetchClosePricesInCent(String tickerSymbol, InclusiveDateRange inclusiveDateRange) {
        throw new UnsupportedOperationException();
    }

    @Override
    public DailyValueSeries fetchClosePrices(String tickerSymbol, InclusiveDateRange dateRange) {
        Chart.Result chartResult = fetchChartWithBackwardDays(tickerSymbol, dateRange);
        double[] closes = chartResult.indicator().quote().close();
        return generateSeries(dateRange, chartResult.timestamp(), closes);
    }

    @Override
    public DailyValueSeries fetchAdjustedClosePrices2(String tickerSymbol, InclusiveDateRange inclusiveDateRange) {
        Chart.Result chartResult = fetchChartWithBackwardDays(tickerSymbol, inclusiveDateRange);
        double[] adjustedCloses = chartResult.indicator().adjClose();
        return generateSeries(inclusiveDateRange, chartResult.timestamp(), adjustedCloses);
    }

    /**
     * Fetches the daily chart from {@link Util#getBackwardDays()} days before the range start, so that the first
     * date of the range has a price to carry forward even if it is not a trading day.
     */
    private Chart.Result fetchChartWithBackwardDays(String tickerSymbol, InclusiveDateRange dateRange) {
        final LocalDate from = dateRange.from()
                .minusDays(Util.getBackwardDays());
        final Instant start = from.atStartOfDay(ZoneOffset.UTC).toInstant();
        final Instant end = dateRange.to().plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        try {
            return chartFetcher.fetchDaily(tickerSymbol, start.getEpochSecond(), end.getEpochSecond())
                    .result();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static DailyValueSeries generateSeries(InclusiveDateRange dateRange, long[] timestamps, double[] values) {
        return () -> new Iterator<>() {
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
                for (i = valueIndex; i < timestamps.length; i++) {
                    //case: current date is 2026-01-02 and timestamps[i] is 2026-01-02 14:30:00
                    if (timestamps[i] > currentDateEpochSecond && timestamps[i] - currentDateEpochSecond < 60 * 60 * 24) {
                        return i;
                    } else if (timestamps[i] > currentDateEpochSecond) {
                        return i - 1;
                    }
                }
                return i - 1;
            }
        };
    }

}
