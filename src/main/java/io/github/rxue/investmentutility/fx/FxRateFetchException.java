package io.github.rxue.investmentutility.fx;

public class FxRateFetchException extends RuntimeException {
    public FxRateFetchException(Throwable e) {
        super("Failed to fetch fx rate", e);
    }
}
