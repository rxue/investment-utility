package io.github.rxue.investmentutility.fx;

import io.github.rxue.investmentutility.vo.DailyDouble;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class DailyFxRateSeries {
    private final List<DailyDouble> values;
    private int index;
    public DailyFxRateSeries(List<DailyDouble> values) {
        this.values = Collections.unmodifiableList(new ArrayList<>(values));
        index = 0;
    }
    DailyDouble get(LocalDate date) {
        while (index < values.size() && index >= 0) {

        }
        throw new IllegalStateException();
    }
}
