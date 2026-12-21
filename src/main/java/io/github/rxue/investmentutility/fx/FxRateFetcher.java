package io.github.rxue.investmentutility.fx;

import io.github.rxue.investmentutility.util.DailyValueSeries;
import io.github.rxue.investmentutility.util.Util;
import io.github.rxue.investmentutility.vo.DailyValue;
import io.github.rxue.investmentutility.vo.InclusiveDateRange;

import java.io.IOException;
import java.time.LocalDate;

public interface FxRateFetcher {

    default DailyValue fetchRateFromEuroTo(String quoteCurrency, LocalDate date) throws IOException,InterruptedException {
        LocalDate adjustedStartDate = date.minusDays(Util.getBackwardDays());
        DailyValueSeries result = fetchRatesFromEuroToOrThrows(quoteCurrency, new InclusiveDateRange(adjustedStartDate, date));
        return result.get(date);
    }
    DailyValueSeries fetchRatesFromEuroToOrThrows(String quoteCurrency, InclusiveDateRange inclusiveDateRange) throws IOException,InterruptedException;
    default DailyValueSeries fetchRatesFromEuroTo(String quoteCurrency, InclusiveDateRange dateRang) {
        try {
            return fetchRatesFromEuroToOrThrows(quoteCurrency, dateRang);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FxRateFetchException(quoteCurrency, e);
        } catch (IOException e) {
            throw new FxRateFetchException(quoteCurrency, e);
        }
    }

}
