package io.github.rxue.investmentutility.marketquote;

import io.github.rxue.investmentutility.vo.FormattedNumber;

public record QuotePrice(FormattedNumber formattedNumber, String currency) implements Comparable<QuotePrice> {
    @Override
    public int compareTo(QuotePrice quotePrice) {
        return formattedNumber.compareTo(quotePrice.formattedNumber);
    }
    @Override
    public String toString() {
        return formattedNumber().formatted() + " " + currency;
    }
}
