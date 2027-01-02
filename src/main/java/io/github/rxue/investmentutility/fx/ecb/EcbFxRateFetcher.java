package io.github.rxue.investmentutility.fx.ecb;

import io.github.rxue.investmentutility.fx.FxRateFetcher;
import io.github.rxue.investmentutility.fx.FxRateList;
import io.github.rxue.investmentutility.util.DailyValueSeries;
import io.github.rxue.investmentutility.util.Util;
import io.github.rxue.investmentutility.vo.DailyValue;
import io.github.rxue.investmentutility.vo.InclusiveDateRange;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.http.HttpClient;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static io.github.rxue.investmentutility.util.Util.getRequestTimeoutSeconds;

public class EcbFxRateFetcher implements FxRateFetcher {
    private final EcbExchangeRateFetcher exchangeRateFetcher;
    public EcbFxRateFetcher(HttpClient httpClient, ObjectMapper objectMapper) {
        exchangeRateFetcher = new EcbExchangeRateFetcher(httpClient, getRequestTimeoutSeconds(), objectMapper);
    }
    public EcbFxRateFetcher(HttpClient httpClient) {
        this(httpClient, new ObjectMapper());
    }

    @Override
    public FxRateList fetchRatesFromEuroToOrThrows(String quoteCurrency, InclusiveDateRange inclusiveDateRange) throws IOException, InterruptedException {
        LocalDate startDate = inclusiveDateRange.from().minusDays(Util.getBackwardDays());
        ExchangeRates exchangeRates = exchangeRateFetcher.fetch(quoteCurrency, startDate, inclusiveDateRange.to());
        return toFxRateSeries(exchangeRates, inclusiveDateRange);
    }
    private FxRateList toFxRateSeries(ExchangeRates exchangeRates, InclusiveDateRange dateRange) {
        LocalDate[] dates = exchangeRates.structure().observationValues().stream()
                .map(ExchangeRates.Structure.ObservationValue::id)
                .toArray(LocalDate[]::new);
        Map<String,Double[]> series = exchangeRates.dataSet().seriesObservations();
        List<DailyValue> result = new ArrayList<>();
        for (int i = 0; i < series.size(); i++) {
            Double value  = series.get(i + "")[0];
            if (value != null)
                result.add(new DailyValue(dates[i], value));
        }
        return new FxRateList(dateRange, trim(result, dateRange.from()));
    }

    /**
     * Removes the leading values that are not needed to get the value of the first date. The latest value on or
     * before the first date is kept, because it is carried forward when the first date has no value of its own.
     *
     * @param extendedDailySeries values in ascending order of date, possibly starting before the first date
     */
    private static List<DailyValue> trim(List<DailyValue> extendedDailySeries, LocalDate firstDate) {
        int start = 0;
        while (start + 1 < extendedDailySeries.size()
                && !extendedDailySeries.get(start + 1).date().isAfter(firstDate)) {
            start++;
        }
        return extendedDailySeries.subList(start, extendedDailySeries.size());
    }


}
