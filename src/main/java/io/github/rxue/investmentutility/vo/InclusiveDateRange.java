package io.github.rxue.investmentutility.vo;

import java.time.LocalDate;
import java.util.Objects;

public record InclusiveDateRange(LocalDate from, LocalDate to) {
    public InclusiveDateRange {
        Objects.requireNonNull(from);
        Objects.requireNonNull(to);
        if (from.isAfter(to))
            throw new IllegalArgumentException(from + " is after " + to);
    }
    public boolean contains(LocalDate date) {
        return !from.isAfter(date) && !to.isBefore(date);
    }
}
