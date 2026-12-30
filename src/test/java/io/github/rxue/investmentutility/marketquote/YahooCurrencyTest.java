package io.github.rxue.investmentutility.marketquote;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class YahooCurrencyTest {

    @Test
    void gbpPenceUsesPounds() {
        assertEquals("GBP", YahooCurrency.majorCurrency("GBp"));
        assertEquals(1.2615, YahooCurrency.toMajorUnits(126.15, "GBp"), 1e-9);
    }

    @Test
    void otherMinorUnitsUseTheMajorCurrency() {
        assertEquals("GBP", YahooCurrency.majorCurrency("GBX"));
        assertEquals("ZAR", YahooCurrency.majorCurrency("ZAc"));
        assertEquals("ILS", YahooCurrency.majorCurrency("ILA"));
        assertEquals(2.5, YahooCurrency.toMajorUnits(250.0, "ZAc"), 1e-9);
    }

    @Test
    void majorCurrenciesAreUnchanged() {
        assertEquals("USD", YahooCurrency.majorCurrency("USD"));
        assertEquals("GBP", YahooCurrency.majorCurrency("GBP"));
        assertEquals(28.34, YahooCurrency.toMajorUnits(28.34, "USD"), 1e-9);
    }
}
