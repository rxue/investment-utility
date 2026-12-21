package io.github.rxue.investmentutility.fx;

public class FxRateFetchException extends RuntimeException {
    public FxRateFetchException(String currency, Throwable e) {
        super("Failed to fetch fx rate series from EURO to " + currency, e);
    }
}
