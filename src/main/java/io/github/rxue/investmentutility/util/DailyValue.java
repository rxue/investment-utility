package io.github.rxue.investmentutility.util;

import java.time.LocalDate;

public record DailyValue<V>(LocalDate date, V value) {
}
