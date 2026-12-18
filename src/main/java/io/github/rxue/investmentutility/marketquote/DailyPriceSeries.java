package io.github.rxue.investmentutility.marketquote;

import io.github.rxue.investmentutility.util.DailyValueSeries;
import io.github.rxue.investmentutility.vo.DailyValue;

import static io.github.rxue.investmentutility.util.Util.EURO;

public interface DailyPriceSeries extends Iterable<DailyValue>, DailyValueSeries {
    String currency();
    default boolean isInEuro() {
        return EURO.equals(currency());
    }
}
