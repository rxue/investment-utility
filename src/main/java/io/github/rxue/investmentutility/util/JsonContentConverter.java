package io.github.rxue.investmentutility.util;

public interface JsonContentConverter<T> {
    T to(String jsonContent);
}
