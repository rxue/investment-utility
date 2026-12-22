package io.github.rxue.investmentutility.marketquote.yahoofinance.chart;

import io.github.rxue.investmentutility.marketquote.PriceSeriesFetcher;
import io.github.rxue.investmentutility.marketquote.DailyPriceSeries;
import io.github.rxue.investmentutility.util.Util;
import io.github.rxue.investmentutility.vo.InclusiveDateRange;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.http.HttpClient;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static io.github.rxue.investmentutility.util.Util.getRequestTimeoutSeconds;

public class YahooPriceSeriesFetcher implements PriceSeriesFetcher {
    private final Query1V8PriceChartFetcher chartFetcher;

    YahooPriceSeriesFetcher(Query1V8PriceChartFetcher chartFetcher) {
        this.chartFetcher = chartFetcher;
    }

    public YahooPriceSeriesFetcher(HttpClient httpClient, ObjectMapper objectMapper) {
        this(new Query1V8PriceChartFetcher(httpClient, getRequestTimeoutSeconds(), objectMapper));
    }

    @Override
    public DailyPriceSeries fetchClosePrices(String tickerSymbol, InclusiveDateRange dateRange) {
        Chart.Result chartResult = fetchChartWithBackwardDays(tickerSymbol, dateRange);
        double[] closes = chartResult.indicator().quote().close();
        return new YahooDailyPriceSeries(dateRange, chartResult.meta().currency(), chartResult.timestamp(), closes);
    }

    @Override
    public DailyPriceSeries fetchAdjustedClosePrices(String tickerSymbol, InclusiveDateRange inclusiveDateRange) {
        Chart.Result chartResult = fetchChartWithBackwardDays(tickerSymbol, inclusiveDateRange);
        double[] adjustedCloses = chartResult.indicator().adjClose();
        return new YahooDailyPriceSeries(inclusiveDateRange, chartResult.meta().currency(), chartResult.timestamp(), adjustedCloses);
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

}
