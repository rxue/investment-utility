package io.github.rxue.investmentutility.v2.vo;

public record FormattedNumber(double rawValue, String formatted) implements Comparable<FormattedNumber> {
    @Override
    public int compareTo(FormattedNumber formattedNumber) {
        return Double.compare(rawValue, formattedNumber.rawValue);
    }
    @Override
    public String toString(){
        return formatted;
    }
}
