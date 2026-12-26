package com.altanarmagan.flightbooking.web.dto;

import com.altanarmagan.flightbooking.domain.Booking;
import com.altanarmagan.flightbooking.domain.BookingStatus;
import com.altanarmagan.flightbooking.domain.CabinClass;
import com.altanarmagan.flightbooking.domain.Flight;
import com.altanarmagan.flightbooking.domain.Passenger;
import java.math.BigDecimal;
import java.time.Instant;

public record BookingResponse(
        String reference,
        BookingStatus status,
        String flightNumber,
        String origin,
        String destination,
        Instant departureTime,
        String seatNumber,
        CabinClass cabinClass,
        Passenger passenger,
        BigDecimal price,
        String currency,
        Instant createdAt,
        Instant cancelledAt) {

    public static BookingResponse from(Booking booking, String currency) {
        Flight flight = booking.getFlight();
        return new BookingResponse(
                booking.getReference(),
                booking.getStatus(),
                flight.getFlightNumber(),
                flight.getOrigin(),
                flight.getDestination(),
                flight.getDepartureTime(),
                booking.getSeat().getSeatNumber(),
                booking.getSeat().getCabinClass(),
                booking.getPassenger(),
                booking.getPrice(),
                currency,
                booking.getCreatedAt(),
                booking.getCancelledAt());
    }
}
