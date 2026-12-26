package com.altanarmagan.flightbooking.service;

import com.altanarmagan.flightbooking.config.BookingProperties;
import com.altanarmagan.flightbooking.domain.CabinClass;
import com.altanarmagan.flightbooking.domain.Flight;
import com.altanarmagan.flightbooking.domain.Seat;
import com.altanarmagan.flightbooking.exception.NotFoundException;
import com.altanarmagan.flightbooking.repository.FlightRepository;
import com.altanarmagan.flightbooking.repository.SeatRepository;
import com.altanarmagan.flightbooking.web.dto.FlightSummary;
import com.altanarmagan.flightbooking.web.dto.SeatMap;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class FlightService {

    private final FlightRepository flights;
    private final SeatRepository seats;
    private final BookingProperties properties;
    private final Clock clock;

    public FlightService(FlightRepository flights, SeatRepository seats, BookingProperties properties, Clock clock) {
        this.flights = flights;
        this.seats = seats;
        this.properties = properties;
        this.clock = clock;
    }

    /** Flights on a route that depart on the given UTC date, earliest first. */
    public List<FlightSummary> search(String origin, String destination, LocalDate date) {
        Instant from = date.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant to = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        List<Flight> found = flights
                .findByOriginAndDestinationAndDepartureTimeGreaterThanEqualAndDepartureTimeLessThanOrderByDepartureTime(
                        origin, destination, from, to);
        if (found.isEmpty()) {
            return List.of();
        }
        // One query for all seat counts instead of one per flight (avoids the N+1 query problem)
        Map<Long, Long> available = new HashMap<>();
        for (Object[] row : seats.countAvailableByFlight(found.stream().map(Flight::getId).toList())) {
            available.put((Long) row[0], (Long) row[1]);
        }
        return found.stream().map(f -> summary(f, available.getOrDefault(f.getId(), 0L))).toList();
    }

    public FlightSummary getFlight(Long id) {
        Flight flight = findFlight(id);
        long available = flight.getSeats().stream().filter(Seat::isAvailable).count();
        return summary(flight, available);
    }

    public SeatMap seatMap(Long flightId) {
        Flight flight = findFlight(flightId);
        List<SeatMap.SeatView> view = seats.findByFlightIdOrderById(flightId).stream()
                .map(s -> new SeatMap.SeatView(s.getSeatNumber(), s.getCabinClass(), s.isAvailable(), s.price()))
                .toList();
        long available = view.stream().filter(SeatMap.SeatView::available).count();
        return new SeatMap(flight.getId(), flight.getFlightNumber(), available, properties.currency(), view);
    }

    /** True while new bookings are still accepted for this flight. */
    boolean isBookable(Flight flight) {
        return clock.instant().isBefore(flight.getDepartureTime().minus(properties.closesBeforeDeparture()));
    }

    private Flight findFlight(Long id) {
        return flights.findById(id).orElseThrow(() -> new NotFoundException("Flight " + id + " not found"));
    }

    private FlightSummary summary(Flight flight, long availableSeats) {
        Map<CabinClass, BigDecimal> fares = new EnumMap<>(CabinClass.class);
        for (CabinClass cabin : CabinClass.values()) {
            fares.put(cabin, cabin.priceFor(flight.getBaseFare()));
        }
        return new FlightSummary(flight.getId(), flight.getFlightNumber(), flight.getOrigin(), flight.getDestination(),
                flight.getDepartureTime(), flight.getArrivalTime(), flight.getAircraftType(), availableSeats, fares,
                properties.currency(), availableSeats > 0 && isBookable(flight));
    }
}
