package io.github.rxue.investmentutility.marketquote;

import io.github.rxue.investmentutility.util.DailyValueSeries;
import io.github.rxue.investmentutility.vo.DailyValue;

public interface DailyPriceSeries extends Iterable<DailyValue>, DailyValueSeries {
    String currency();
}
