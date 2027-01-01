package io.github.rxue.investmentutility.marketquote;

/**
 * Yahoo Finance quotes some markets in a minor unit, such as GBp for pence.
 * ECB exchange rates are published for the major currency, so those quotes
 * have to be scaled before they can be converted to euro.
 */
public final class YahooCurrency {
    private YahooCurrency() {}

    /**
     * @param yahooCurrency the currency code returned by Yahoo, for example "GBp" or "USD"
     * @return the ISO currency ECB publishes a rate for
     */
    public static String majorCurrency(String yahooCurrency) {
        return switch (yahooCurrency) {
            case "GBp", "GBX" -> "GBP";
            case "ZAc" -> "ZAR";
            case "ILA" -> "ILS";
            default -> yahooCurrency;
        };
    }

    /**
     * @param amount a price in the unit Yahoo reported
     * @param yahooCurrency the currency code returned by Yahoo
     * @return the same price in the major currency unit
     */
    public static double toMajorUnits(double amount, String yahooCurrency) {
        return switch (yahooCurrency) {
            case "GBp", "GBX", "ZAc", "ILA" -> amount / 100.0;
            default -> amount;
        };
    }
}
