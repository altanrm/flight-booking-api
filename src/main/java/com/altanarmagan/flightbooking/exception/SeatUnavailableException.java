package com.altanarmagan.flightbooking.exception;

/** Someone else holds the seat. Mapped to HTTP 409. */
public class SeatUnavailableException extends RuntimeException {

    public SeatUnavailableException(String seatNumber, String flightNumber) {
        super("Seat " + seatNumber + " on flight " + flightNumber + " is no longer available");
    }
}
