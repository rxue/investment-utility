package io.github.rxue.investmentutility.v2.fx;

import io.github.rxue.investmentutility.v2.util.DailyValue;
import io.github.rxue.investmentutility.v2.util.ErrorResult;
import io.github.rxue.investmentutility.v2.util.Result;
import io.github.rxue.investmentutility.v2.vo.InclusiveDateRange;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

public interface FxRateFetcher {
    /**
     *
     * @param quoteCurrency the quote currency
     * @param inclusiveDateRange the inclusive date range
     * @return
     */
    Result<List<DailyValue<Double>>> fetchRatesFromEuroTo(String quoteCurrency, InclusiveDateRange inclusiveDateRange);

    default Result<DailyValue<Double>> fetchRateFromEuroTo(String quoteCurrency, LocalDate date) {
        Result<List<DailyValue<Double>>> result = fetchRatesFromEuroTo(quoteCurrency, new InclusiveDateRange(date.minusDays(7), date));
        return switch (result) {
          case Result.Success(List<DailyValue<Double>> dailyValues) -> new Result.Success<>(dailyValues.get(dailyValues.size()-1));
          case ErrorResult.ResponseErrorResult f -> f;
          case ErrorResult.TechnicalErrorResult t -> t;
        };
    }

    List<DailyValue<Double>> fetchRatesFromEuroToOrThrow(String quoteCurrency, InclusiveDateRange inclusiveDateRange) throws IOException,InterruptedException;

    default DailyValue<Double> fetchRateFromEuroToOrThrow(String quoteCurrency, LocalDate date) throws IOException,InterruptedException {
        List<DailyValue<Double>> result = fetchRatesFromEuroToOrThrow(quoteCurrency, new InclusiveDateRange(date.minusDays(7), date));
        return result.get(result.size()-1);
    }


}
