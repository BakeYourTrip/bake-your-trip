package com.bakeyourtrip.common;

import java.util.List;

import org.springframework.http.HttpStatus;

/** Validated {@code page} (0-based) and {@code size} (default 20, maximum 100) request parameters. */
public record Paging(int page, int size) {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    public static Paging of(Integer page, Integer size) {
        int p = page == null ? 0 : page;
        int s = size == null ? DEFAULT_SIZE : size;
        if (p < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_paging", "page must be 0 or greater");
        }
        if (s < 1 || s > MAX_SIZE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_paging", "size must be between 1 and " + MAX_SIZE);
        }
        return new Paging(p, s);
    }

    public int offset() {
        return page * size;
    }

    public <T> Page<T> result(List<T> items, long total) {
        return new Page<>(items, page, size, total);
    }
}
