package io.github.rxue.investmentutility.vo;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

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

    /**
     * Returns the range between the given date and the nearest boundary of this range.
     * <p>
     * Both ends of the returned range are inclusive, so it shares one day with this range:
     * {@link #from()} when the date is before this range, {@link #to()} when it is after.
     *
     * @param date the date to compare with this range
     * @return the range from {@code date} to {@link #from()} if the date is before this range,
     *         the range from {@link #to()} to {@code date} if it is after this range,
     *         or an empty {@code Optional} if this range contains the date
     */
    public Optional<InclusiveDateRange> gapTo(LocalDate date) {
        if (date.isBefore(from)) {
            return Optional.of(new InclusiveDateRange(date, from.minusDays(1)));
        } else if (date.isAfter(to)) {
            return Optional.of(new InclusiveDateRange(to.plusDays(1), date));
        }
        return Optional.empty();
    }
}
