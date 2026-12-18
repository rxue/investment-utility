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
        DailyValueSeries result = fetchRatesFromEuroTo(quoteCurrency, new InclusiveDateRange(adjustedStartDate, date));
        return result.get(date);
    }
    DailyValueSeries fetchRatesFromEuroTo(String quoteCurrency, InclusiveDateRange inclusiveDateRange) throws IOException,InterruptedException;

}
