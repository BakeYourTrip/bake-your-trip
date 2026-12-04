package com.bakeyourtrip.supplier;

/** The hub did not answer in time, could not be reached, or answered 503. */
public class HubUnavailableException extends RuntimeException {

    public HubUnavailableException(String message) {
        super(message);
    }

    public HubUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
