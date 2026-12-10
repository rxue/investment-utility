package io.github.rxue.investmentutility.util;

public sealed interface Result<T> permits Result.Success,Failure {
    record Success<T>(T value) implements Result<T> {
    }
}
