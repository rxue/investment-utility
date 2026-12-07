package io.github.rxue.investmentutility.v2.util;

public sealed interface ErrorResult<T> extends Result<T> permits ErrorResult.ResponseErrorResult, ErrorResult.TechnicalErrorResult {
    record ResponseErrorResult<T>(int errorStatusCode, String description) implements ErrorResult<T> {
    }
    record TechnicalErrorResult<T>(String description, Throwable cause) implements ErrorResult<T> {
    }
}
