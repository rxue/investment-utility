package io.github.rxue.investmentutility.marketquote.yahoofinance.chart;

import io.github.rxue.investmentutility.marketquote.PriceSeriesFetcher;
import io.github.rxue.investmentutility.marketquote.DailyPriceSeries;
import io.github.rxue.investmentutility.util.Failure.TechnicalError;
import io.github.rxue.investmentutility.util.Result;
import io.github.rxue.investmentutility.vo.InclusiveDateRange;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.http.HttpClient;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.function.Function;

public class YahooPriceSeriesFetcher implements PriceSeriesFetcher {
    private final Query1V8PriceChartFetcher chartFetcher;
    YahooPriceSeriesFetcher(Query1V8PriceChartFetcher chartFetcher) {
        this.chartFetcher = chartFetcher;
    }
    public YahooPriceSeriesFetcher(HttpClient httpClient, ObjectMapper objectMapper) {
        this(new Query1V8PriceChartFetcher(httpClient, objectMapper));
    }


    private <T> Result<T> fetchDaily(String tickerSymbol, InclusiveDateRange inclusiveDateRange, Function<Chart.Result,T> pricesParser) {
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
    public DailyPriceSeries<Double> fetchClosePrices(String tickerSymbol, InclusiveDateRange dateRange) {
        final Instant start = dateRange.from().atStartOfDay(ZoneOffset.UTC).toInstant();
        final Instant end = dateRange.to().plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        try {
            Chart.Result chartResult = chartFetcher.fetchDaily(tickerSymbol, start.getEpochSecond(), end.getEpochSecond())
                    .result();
            long[] timestamps = chartResult.timestamp();
            Double[] closes = Arrays.stream(chartResult.indicator().quote().close())
                    .boxed()
                    .toArray(Double[]::new);
            return new YahooDailyPriceSeries<>(chartResult.meta().currency(), timestamps, closes);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

}
