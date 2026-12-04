package com.bakeyourtrip.supplier;

/** The hub refused the request with a 4xx answer ({@code {code, message}}). */
public class HubRejectedException extends RuntimeException {

    private final String code;

    public HubRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
