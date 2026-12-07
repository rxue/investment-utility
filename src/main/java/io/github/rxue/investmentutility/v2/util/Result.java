package io.github.rxue.investmentutility.v2.util;

public sealed interface Result<T> permits Result.Success, ErrorResult {
    record Success<T>(T value) implements Result<T> {}
}
