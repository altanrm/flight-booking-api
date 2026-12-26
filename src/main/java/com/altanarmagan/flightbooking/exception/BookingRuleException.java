package com.altanarmagan.flightbooking.exception;

/** The request is valid but breaks a business rule, e.g. booking after check-in closed. Mapped to HTTP 409. */
public class BookingRuleException extends RuntimeException {

    public BookingRuleException(String message) {
        super(message);
    }
}
