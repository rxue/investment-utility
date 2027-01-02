package io.github.rxue.investmentutility.fx.ecb;

import io.github.rxue.investmentutility.fx.FxRateFetcher;
import io.github.rxue.investmentutility.fx.FxRateList;
import io.github.rxue.investmentutility.vo.DailyValue;
import io.github.rxue.investmentutility.vo.InclusiveDateRange;
import org.junit.jupiter.api.Test;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class EcbFxRateFetcherIT {
    private final HttpClient httpClient = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final FxRateFetcher fetcher = new EcbFxRateFetcher(httpClient);

    @Test
    void fetch_first_date_does_not_have_rate() {
        // ECB has no rate on the holiday Friday 1.1.2027 nor on Saturday 2.1.2027
        final LocalDate start = LocalDate.of(2026, 12, 27);
        final LocalDate end = LocalDate.of(2026, 12, 28);
        FxRateList rates = fetcher.fetchRatesFromEuroTo("USD", new InclusiveDateRange(start, end));
        // the rate of Thursday 31.12.2026 is carried forward
        DailyValue lastRate = new DailyValue(LocalDate.of(2026, 12, 28), 1.0677);
        assertEquals(lastRate, rates.get(end), "Monday");
        assertEquals(new DailyValue(LocalDate.of(2026, 12, 24), 1.0695),
                rates.get(start), "Sunday, no fx rate");
    }
}
