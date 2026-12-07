package io.github.rxue.investmentutility.v2.fx.ecb;

import io.github.rxue.investmentutility.v2.fx.FxRateFetcher;
import io.github.rxue.investmentutility.v2.util.DailyValue;
import io.github.rxue.investmentutility.v2.util.ErrorResult.TechnicalErrorResult;
import io.github.rxue.investmentutility.v2.util.Result;
import io.github.rxue.investmentutility.v2.vo.InclusiveDateRange;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.http.HttpClient;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class EcbFxRateFetcher implements FxRateFetcher {
    private final EcbExchangeRateFetcher exchangeRateFetcher;
    public EcbFxRateFetcher(HttpClient httpClient, ObjectMapper objectMapper) {
        exchangeRateFetcher = new EcbExchangeRateFetcher(httpClient, objectMapper);
    }
    public EcbFxRateFetcher(HttpClient httpClient) {
        this(httpClient, new ObjectMapper());
    }

    @Override
    public Result<List<DailyValue<Double>>> fetchRatesFromEuroTo(String quoteCurrency, InclusiveDateRange inclusiveDateRange) {
        try {
            return new Result.Success<>(fetchRatesFromEuroToOrThrow(quoteCurrency, inclusiveDateRange));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new TechnicalErrorResult<>("Task canceled", e);
        } catch (IOException e) {
            return new TechnicalErrorResult<>("Network connection error", e);
        }
    }

    @Override
    public List<DailyValue<Double>> fetchRatesFromEuroToOrThrow(String quoteCurrency, InclusiveDateRange inclusiveDateRange) throws IOException,InterruptedException{
        LocalDate startDate = inclusiveDateRange.from();
        ExchangeRates exchangeRates = exchangeRateFetcher.fetch(quoteCurrency, startDate, inclusiveDateRange.to());
        return toValueSeries(exchangeRates, inclusiveDateRange.to());
    }

    private List<DailyValue<Double>> toValueSeries(ExchangeRates exchangeRates, LocalDate inclusiveEndDate) {
        LocalDate[] dates = exchangeRates.structure().observationValues().stream()
                .map(ExchangeRates.Structure.ObservationValue::id)
                .toArray(LocalDate[]::new);
        Map<String,Double[]> series = exchangeRates.dataSet().seriesObservations();
        List<DailyValue<Double>> result = new ArrayList<>();
        for (int i = 0; i < series.size(); i++) {
            result.add(new DailyValue<>(dates[i], series.get(i + "")[0]));
        }
        return Collections.unmodifiableList(result);
    }

}
