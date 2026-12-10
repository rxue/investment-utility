package io.github.rxue.investmentutility.vo;

import java.time.LocalDate;

public record DailyValue<V>(LocalDate date, V value) {
}
