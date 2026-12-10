package io.github.rxue.investmentutility.vo;

import java.util.Locale;

public record FormattedNumber(double rawValue, String formatted) implements Comparable<FormattedNumber> {
    @Override
    public int compareTo(FormattedNumber formattedNumber) {
        return Double.compare(rawValue, formattedNumber.rawValue);
    }
    @Override
    public String toString(){
        return formatted;
    }

    public static FormattedNumber ofMoney(double valueInEuro) {
        return new FormattedNumber(valueInEuro, String.format(Locale.US, "%.2f", valueInEuro));
    }

}
