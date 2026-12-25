package io.github.rxue.investmentutility.fx;

import io.github.rxue.investmentutility.util.DailyValueSeries;
import io.github.rxue.investmentutility.vo.DailyValue;
import io.github.rxue.investmentutility.vo.InclusiveDateRange;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class FxRateList implements DailyValueSeries {
    private final InclusiveDateRange dateRange;
    private final List<DailyValue> values;
    private int index;
    public FxRateList(InclusiveDateRange dateRage, List<DailyValue> values) {
        this.dateRange = dateRage;
        this.values = Collections.unmodifiableList(new ArrayList<>(values));
        this.index = 0;
    }

    public List<DailyValue> values() {
        return values;
    }

    /**
     *
     * @param date
     * @return
     */
    @Override
    public DailyValue get(LocalDate date) {
        if (!dateRange.contains(date))
            throw new IllegalArgumentException();
        DailyValue last = values.getLast();
        if (!date.isBefore(last.date()))
            return last;
        while (index >= 0 && index < values.size()) {
            DailyValue current = values.get(index);
            LocalDate currentDate = current.date();
            if (index == values.size()-1) {
                if (date.isBefore(currentDate)) {
                    index--;
                } else {
                    return current;
                }
            } else {
                if (date.isAfter(currentDate)) {
                    if (date.isBefore(values.get(index+1).date()))
                        return current;
                    else
                        index++;
                } else if (date.equals(currentDate)) {
                    return current;
                } else if (index > 0) {
                    index--;
                }
            }
        }
        throw new IllegalStateException();
    }
}
