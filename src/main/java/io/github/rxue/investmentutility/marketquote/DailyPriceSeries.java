package io.github.rxue.investmentutility.marketquote;

import io.github.rxue.investmentutility.vo.DailyDouble;

public interface DailyPriceSeries extends Iterable<DailyDouble> {
    String currency();
}
