package io.github.rxue.investmentutility.marketquote;

import io.github.rxue.investmentutility.vo.DailyValueSeries;
import io.github.rxue.investmentutility.vo.InclusiveDateRange;

public interface PriceSeriesFetcher {

    DailyValueSeries fetchClosePrices(String tickerSymbol, InclusiveDateRange dateRange);

    /**
     * etch the daily adjusted close price series of the given date range
     * @param tickerSymbol
     * @param inclusiveDateRange
     * @return
     */
    DailyValueSeries fetchAdjustedClosePrices(String tickerSymbol, InclusiveDateRange inclusiveDateRange);

}
