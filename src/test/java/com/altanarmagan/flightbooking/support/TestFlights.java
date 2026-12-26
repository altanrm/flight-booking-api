package com.altanarmagan.flightbooking.support;

import com.altanarmagan.flightbooking.domain.CabinClass;
import com.altanarmagan.flightbooking.domain.Flight;
import com.altanarmagan.flightbooking.repository.BookingRepository;
import com.altanarmagan.flightbooking.repository.FlightRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;

/** Creates small flights for tests: seats 1A and 1C in business, rows 2-3 (A-F) in economy. */
@Component
public class TestFlights {

    private final FlightRepository flights;
    private final BookingRepository bookings;

    public TestFlights(FlightRepository flights, BookingRepository bookings) {
        this.flights = flights;
        this.bookings = bookings;
    }

    public Flight create(String flightNumber, String origin, String destination, Instant departure) {
        Flight flight = new Flight(flightNumber, origin, destination, departure, Duration.ofHours(4), "A321neo",
                new BigDecimal("100.00"));
        flight.addSeat("1A", CabinClass.BUSINESS);
        flight.addSeat("1C", CabinClass.BUSINESS);
        for (int row = 2; row <= 3; row++) {
            for (char letter : "ABCDEF".toCharArray()) {
                flight.addSeat(row + String.valueOf(letter), CabinClass.ECONOMY);
            }
        }
        return flights.save(flight);
    }

    public void deleteAll() {
        bookings.deleteAll();
        flights.deleteAll();
    }
}
