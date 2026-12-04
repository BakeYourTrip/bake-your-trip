package com.bakeyourtrip.common;

import java.util.List;
import java.util.function.Function;

public record Page<T>(List<T> items, int page, int size, long total) {

    public <R> Page<R> map(Function<? super T, ? extends R> fn) {
        return new Page<>(items.stream().<R>map(fn).toList(), page, size, total);
    }
}
