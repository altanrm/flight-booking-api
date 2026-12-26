package com.altanarmagan.flightbooking.exception;

/** The requested flight, seat or booking does not exist. Mapped to HTTP 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
