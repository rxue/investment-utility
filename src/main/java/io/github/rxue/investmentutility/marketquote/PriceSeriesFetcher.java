package io.github.rxue.investmentutility.marketquote;

import io.github.rxue.investmentutility.vo.InclusiveDateRange;

public interface PriceSeriesFetcher {

    DailyPriceSeries fetchClosePrices(String tickerSymbol, InclusiveDateRange dateRange);

    /**
     * etch the daily adjusted close price series of the given date range
     * @param tickerSymbol
     * @param inclusiveDateRange
     * @return
     */
    DailyPriceSeries fetchAdjustedClosePrices(String tickerSymbol, InclusiveDateRange inclusiveDateRange);

}
