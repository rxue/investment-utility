package io.github.rxue.investmentutility.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UtilTest {
    private static final BigDecimal PRICE = new BigDecimal("10.10");
    private static final BigDecimal CHARGE = new BigDecimal("4.95");

    @Test
    void calculateSettlementAmount_buy_addsChargeToCost() {
        assertEquals(new BigDecimal("105.95"), Util.calculateSettlementAmount(PRICE, 10, CHARGE));
    }

    @Test
    void calculateSettlementAmount_sell_deductsChargeFromProceeds() {
        assertEquals(new BigDecimal("-96.05"), Util.calculateSettlementAmount(PRICE, -10, CHARGE));
    }
}
