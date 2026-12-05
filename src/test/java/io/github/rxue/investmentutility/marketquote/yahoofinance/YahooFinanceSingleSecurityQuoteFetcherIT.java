package io.github.rxue.investmentutility.marketquote.yahoofinance;

import io.github.rxue.investmentutility.marketquote.QuoteMetric;
import io.github.rxue.investmentutility.marketquote.QuoteFetcher;
import io.github.rxue.investmentutility.vo.QuotePrice;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.SequencedSet;

import io.github.rxue.investmentutility.vo.NumberWithFormat;

import static io.github.rxue.investmentutility.marketquote.QuoteMetric.*;
import static org.junit.jupiter.api.Assertions.*;

public class YahooFinanceSingleSecurityQuoteFetcherIT {
    private final HttpClient httpClient = HttpClient.newBuilder()
            .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final QuoteFetcher quoteFetcher = new YahooFinanceQuoteFetcher(httpClient,"EUR");

    @Test
    void findMetricValues_latestMarketPriceAndDividendYield() {
        SequencedSet<QuoteMetric> quoteMetrics = new LinkedHashSet<>(
                List.of(REGULAR_MARKET_PRICE, DIVIDEND_YIELD, REGULAR_MARKET_PRICE_IN_REPORT_CURRENCY)
        );

        Map<QuoteMetric, Comparable<?>> values = quoteFetcher.fetch("AAPL", quoteMetrics);

        assertEquals(quoteMetrics, values.keySet());
        QuotePrice latestMarketQuotePrice = (QuotePrice) values.get(REGULAR_MARKET_PRICE);
        assertTrue(latestMarketQuotePrice.value().signum() > 0, "latest market price should be positive but was " + latestMarketQuotePrice.value());
        assertEquals("USD", latestMarketQuotePrice.currency());
        // the dividend yield is a fraction, e.g. 0.004 for 0.4%
        BigDecimal dividendYield = ((NumberWithFormat) values.get(DIVIDEND_YIELD)).value();
        assertTrue(dividendYield.signum() > 0 && dividendYield.compareTo(BigDecimal.ONE) < 0, "dividend yield should be between 0 and 1 but was " + dividendYield);
        //price in report currency, which is converted by using the fetched fx rate
        BigDecimal regularMarketPriceInReportCurrency = ((QuotePrice) values.get(REGULAR_MARKET_PRICE_IN_REPORT_CURRENCY)).value();
        assertTrue(regularMarketPriceInReportCurrency.signum() > 0, "price in report currency (EURO) should be between 0 and 1 but was " + regularMarketPriceInReportCurrency);
    }

    @Test
    void findMetricValues_latestMarketPriceInReportCurrency_for_finnish_stock() {
        SequencedSet<QuoteMetric> quoteMetrics = new LinkedHashSet<>(List.of(REGULAR_MARKET_PRICE_IN_REPORT_CURRENCY));

        Map<QuoteMetric, Comparable<?>> values = quoteFetcher.fetch("ELISA.HE", quoteMetrics);

        //price in report currency, which is converted by using the fetched fx rate
        BigDecimal regularMarketPriceInReportCurrency = ((QuotePrice) values.get(REGULAR_MARKET_PRICE_IN_REPORT_CURRENCY)).value();
        assertTrue(regularMarketPriceInReportCurrency.signum() > 0, "price in report currency (EURO) should be between 0 and 1 but was " + regularMarketPriceInReportCurrency);

    }

}
