package io.github.rxue.investmentutility.vo;

import java.math.BigDecimal;

/**
 * A number with format:
 *  - example 1: a percentage can be NumberWithFormat(new BigDeciaml("0.1111111"), "11.11%")
 *  - example 2: a normal number can be NumberWithFormat(new BigDeciaml("0.1111111"), "0.11")
 * @param value
 * @param formatted
 */
public record NumberWithFormat(BigDecimal value, String formatted) implements Comparable<NumberWithFormat> {
    @Override
    public String toString() {
        return formatted;
    }

    @Override
    public int compareTo(NumberWithFormat another) {
        return value.compareTo(another.value);
    }
}
