package io.github.rxue.investmentutility.vo;

import java.util.Objects;

public record Money(FormattedNumber formattedNumber, String currency) implements Comparable<Money> {
    public Money {
        Objects.requireNonNull(formattedNumber, "formattedNumber must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
    }
    @Override
    public int compareTo(Money money) {
        return formattedNumber.compareTo(money.formattedNumber);
    }
    @Override
    public String toString() {
        return formattedNumber().formatted() + " " + currency;
    }
}
