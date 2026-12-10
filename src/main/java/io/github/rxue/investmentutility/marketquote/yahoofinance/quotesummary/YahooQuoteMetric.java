package io.github.rxue.investmentutility.marketquote.yahoofinance.quotesummary;

enum YahooQuoteMetric {
    CURRENCY("price"), LONG_NAME("price"), REGULAR_MARKET_PRICE("price"),REGULAR_MARKET_CHANGE_PERCENT("price");
    private final String module;
    YahooQuoteMetric(String module) {
        this.module = module;
    }
    String module() {
        return module;
    }
}
