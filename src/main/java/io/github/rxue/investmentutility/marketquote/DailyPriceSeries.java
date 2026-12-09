package io.github.rxue.investmentutility.marketquote;

import io.github.rxue.investmentutility.util.DailyValue;

import java.util.List;

public interface DailyPriceSeries<V> {
    String currency();
    List<DailyValue<V>> dailyValues();
}
