package io.github.rxue.investmentutility.marketquote;

import io.github.rxue.investmentutility.util.Result;
import io.github.rxue.investmentutility.vo.DailyValue;
import io.github.rxue.investmentutility.vo.DailyValueSeries;
import io.github.rxue.investmentutility.vo.InclusiveDateRange;

public interface PriceSeriesFetcher {
    /**
     * fetch the daily ajusted close price series of the given period
     * @param tickerSymbol
     * @param inclusiveDateRange
     * @return
     */
    Result<DailyPriceSeries<Double>> fetchAdjustedClosePrices(String tickerSymbol, InclusiveDateRange inclusiveDateRange);
    Result<DailyPriceSeries<Long>> fetchClosePricesInCent(String tickerSymbol, InclusiveDateRange inclusiveDateRange);
    DailyValueSeries fetchClosePrices(String tickerSymbol, InclusiveDateRange dateRange);
    DailyValueSeries fetchAdjustedClosePrices2(String tickerSymbol, InclusiveDateRange inclusiveDateRange);

}
