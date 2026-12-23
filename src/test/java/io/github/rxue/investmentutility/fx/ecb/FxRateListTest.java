package io.github.rxue.investmentutility.fx.ecb;

import io.github.rxue.investmentutility.fx.FxRateList;
import io.github.rxue.investmentutility.util.DailyValueSeries;
import io.github.rxue.investmentutility.vo.DailyValue;
import io.github.rxue.investmentutility.vo.InclusiveDateRange;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// a separate thread is needed for the timeout to stop waiting for a lookup that never ends
@Timeout(value = 2, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class FxRateListTest {
    private static final DailyValue DEC_29 = new DailyValue(LocalDate.of(2025, 12, 29), 1.1766);
    private static final DailyValue DEC_30 = new DailyValue(LocalDate.of(2025, 12, 30), 1.1757);
    private static final DailyValue DEC_31 = new DailyValue(LocalDate.of(2025, 12, 31), 1.1750);
    private static final DailyValue JAN_2 = new DailyValue(LocalDate.of(2026, 1, 2), 1.1721);
    private static final DailyValue JAN_5 = new DailyValue(LocalDate.of(2026, 1, 5), 1.1664);

    // sample rates start before the range; there is none on the holiday 1.1.2026 nor on the weekend 3.-4.1.2026
    private final DailyValueSeries series = new FxRateList(
            new InclusiveDateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 5)),
            List.of(DEC_29, DEC_30, DEC_31, JAN_2, JAN_5));

    @Test
    void get_dates_ascending() {
        assertEquals(DEC_31, series.get(LocalDate.of(2026, 1, 1)), "Thursday, holiday");
        assertEquals(JAN_2, series.get(LocalDate.of(2026, 1, 2)), "Friday");
        assertEquals(JAN_2, series.get(LocalDate.of(2026, 1, 3)), "Saturday");
        assertEquals(JAN_2, series.get(LocalDate.of(2026, 1, 4)), "Sunday");
        assertEquals(JAN_5, series.get(LocalDate.of(2026, 1, 5)), "Monday");
    }

    @Test
    void get_dates_descending() {
        assertEquals(JAN_5, series.get(LocalDate.of(2026, 1, 5)), "Monday");
        assertEquals(JAN_2, series.get(LocalDate.of(2026, 1, 4)), "Sunday");
        assertEquals(JAN_2, series.get(LocalDate.of(2026, 1, 3)), "Saturday");
        assertEquals(JAN_2, series.get(LocalDate.of(2026, 1, 2)), "Friday");
        assertEquals(DEC_31, series.get(LocalDate.of(2026, 1, 1)), "Thursday, holiday");
    }

    @Test
    void get_date_out_of_range() {
        // 31.12.2025 has a rate, but is before the range
        assertThrows(IllegalArgumentException.class, () -> series.get(LocalDate.of(2025, 12, 31)));
        assertThrows(IllegalArgumentException.class, () -> series.get(LocalDate.of(2026, 1, 6)));
    }
}
