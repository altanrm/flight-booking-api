package com.altanarmagan.flightbooking.service;

import com.altanarmagan.flightbooking.config.BookingProperties;
import com.altanarmagan.flightbooking.domain.Booking;
import com.altanarmagan.flightbooking.domain.BookingStatus;
import com.altanarmagan.flightbooking.domain.Flight;
import com.altanarmagan.flightbooking.domain.Passenger;
import com.altanarmagan.flightbooking.domain.Seat;
import com.altanarmagan.flightbooking.exception.BookingRuleException;
import com.altanarmagan.flightbooking.exception.NotFoundException;
import com.altanarmagan.flightbooking.exception.SeatUnavailableException;
import com.altanarmagan.flightbooking.repository.BookingRepository;
import com.altanarmagan.flightbooking.repository.FlightRepository;
import com.altanarmagan.flightbooking.repository.SeatRepository;
import com.altanarmagan.flightbooking.web.dto.BookingRequest;
import com.altanarmagan.flightbooking.web.dto.BookingResponse;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final BookingRepository bookings;
    private final SeatRepository seats;
    private final FlightRepository flights;
    private final BookingReferenceGenerator references;
    private final BookingProperties properties;
    private final Clock clock;

    public BookingService(BookingRepository bookings, SeatRepository seats, FlightRepository flights,
                          BookingReferenceGenerator references, BookingProperties properties, Clock clock) {
        this.bookings = bookings;
        this.seats = seats;
        this.flights = flights;
        this.references = references;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Books one seat. The seat row is locked for the rest of the transaction, so two requests for
     * the same seat are handled one after the other: the first succeeds, the second gets a 409.
     */
    @Transactional
    public BookingResponse book(BookingRequest request) {
        String seatNumber = request.seatNumber().toUpperCase(Locale.ROOT);
        Seat seat = seats.findForUpdate(request.flightId(), seatNumber)
                .orElseThrow(() -> seatNotFound(request.flightId(), seatNumber));
        Flight flight = seat.getFlight();
        Instant now = clock.instant();

        Instant closesAt = flight.getDepartureTime().minus(properties.closesBeforeDeparture());
        if (!now.isBefore(closesAt)) {
            throw new BookingRuleException("Booking for flight " + flight.getFlightNumber() + " closed at " + closesAt);
        }
        if (!seat.isAvailable()) {
            throw new SeatUnavailableException(seatNumber, flight.getFlightNumber());
        }

        seat.reserve();
        var details = request.passenger();
        Passenger passenger = new Passenger(details.firstName().strip(), details.lastName().strip(),
                details.email().strip().toLowerCase(Locale.ROOT));
        Booking booking = bookings.save(new Booking(references.next(bookings::existsByReference), seat, passenger, now));
        log.info("Booked {} seat {} as {}", flight.getFlightNumber(), seatNumber, booking.getReference());
        return BookingResponse.from(booking, properties.currency());
    }

    @Transactional(readOnly = true)
    public BookingResponse get(String reference) {
        return BookingResponse.from(find(reference), properties.currency());
    }

    /** Cancels a booking and frees the seat. The booking is kept with status CANCELLED for the record. */
    @Transactional
    public BookingResponse cancel(String reference) {
        Booking booking = find(reference);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingRuleException("Booking " + booking.getReference() + " is already cancelled");
        }
        Instant now = clock.instant();
        Instant deadline = booking.getFlight().getDepartureTime().minus(properties.cancellationDeadline());
        if (!now.isBefore(deadline)) {
            throw new BookingRuleException("Cancellation for booking " + booking.getReference() + " closed at " + deadline);
        }
        seats.findByIdForUpdate(booking.getSeat().getId());  // same lock as booking, so the two cannot interleave
        booking.cancel(now);
        log.info("Cancelled booking {}", booking.getReference());
        return BookingResponse.from(booking, properties.currency());
    }

    private Booking find(String reference) {
        return bookings.findByReference(reference.toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new NotFoundException("Booking " + reference + " not found"));
    }

    private NotFoundException seatNotFound(Long flightId, String seatNumber) {
        return flights.findById(flightId)
                .map(f -> new NotFoundException("Seat " + seatNumber + " does not exist on flight " + f.getFlightNumber()))
                .orElseGet(() -> new NotFoundException("Flight " + flightId + " not found"));
    }
}
