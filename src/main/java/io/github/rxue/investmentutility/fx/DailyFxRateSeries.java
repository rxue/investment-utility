package io.github.rxue.investmentutility.fx;

import io.github.rxue.investmentutility.vo.DailyValue;

import java.time.LocalDate;

public interface DailyFxRateSeries {
    DailyValue get(LocalDate date);
}
