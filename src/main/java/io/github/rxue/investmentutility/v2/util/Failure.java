package io.github.rxue.investmentutility.v2.util;

public sealed interface Failure<T> extends Result<T> {
    record ResponseError<T>(int errorStatusCode, String description) implements Failure<T> {
    }
    record TechnicalError<T>(String description, Throwable cause) implements Failure<T> {
    }
}
