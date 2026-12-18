package io.github.rxue.investmentutility.util;

import io.github.rxue.investmentutility.vo.DailyValue;

import java.time.LocalDate;

public interface DailyValueSeries {
    DailyValue get(LocalDate date);
}
