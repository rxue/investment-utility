package io.github.rxue.investmentutility.marketquote;

import io.github.rxue.investmentutility.vo.FormattedNumber;

import java.util.Objects;

public record QuotePrice(FormattedNumber formattedNumber, String currency) implements Comparable<QuotePrice> {
    public QuotePrice {
        Objects.requireNonNull(formattedNumber, "formattedNumber must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
    }
    @Override
    public int compareTo(QuotePrice quotePrice) {
        return formattedNumber.compareTo(quotePrice.formattedNumber);
    }
    @Override
    public String toString() {
        return formattedNumber().formatted() + " " + currency;
    }
}
