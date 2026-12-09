package io.github.rxue.investmentutility.marketquote;

import io.github.rxue.investmentutility.vo.Metric;

public enum QuoteMetric implements Metric {
    LONG_NAME,REGULAR_MARKET_PRICE,REGULAR_MARKET_CHANGE_PERCENT,REGULAR_MARKET_PRICE_IN_EURO;
    @Override
    public String label() {
        return toString();
    }
}
