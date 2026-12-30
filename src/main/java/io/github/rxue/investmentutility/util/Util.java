package io.github.rxue.investmentutility.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.Properties;

public class Util {
    private Util() {}
    private static final Properties PROPS = load();
    public static final int OK = 200;
    private static Properties load() {
        Properties p = new Properties();
        // library defaults
        try (InputStream in = Util.class.getClassLoader().getResourceAsStream("utility.properties")) {
            if (in != null) p.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load " + "utility.properties", e);
        }
        return p;
    }
    public static int getIntPropertyValue(String property, int defaultValue) {
        String backwardDays = System.getProperty(property);
        if (backwardDays == null) {
            backwardDays = PROPS.getProperty(property, defaultValue + "");
        }
        return Integer.parseInt(backwardDays);
    }
    public static int getBackwardDays() {
        return getIntPropertyValue("utility.fetch.backward-days", 5);
    }
    public static int getRequestTimeoutSeconds() {
        return getIntPropertyValue("utility.http.request.timeout.second", 20);
    }
    public static String EURO = "EUR";
    /**
     * @param shareAmount positive when buying, negative when selling
     * @return money to pay including the transaction charge; a negative value is money to receive
     */
    public static BigDecimal calculateSettlementAmount(BigDecimal price, int shareAmount, BigDecimal transactionCharge) {
        return price.multiply(BigDecimal.valueOf(shareAmount)).add(transactionCharge);
    }

}
