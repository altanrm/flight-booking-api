package com.altanarmagan.flightbooking.config;

import com.altanarmagan.flightbooking.domain.CabinClass;
import com.altanarmagan.flightbooking.domain.Flight;
import com.altanarmagan.flightbooking.repository.FlightRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fills the in-memory database with a week of demo flights so the API can be tried right away.
 * Flight numbers use the placeholder carrier code "XX": the schedule is fictional.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final int DAYS = 7;

    private record Route(String flightNumber, String origin, String destination, LocalTime departureUtc,
                         Duration blockTime, String aircraftType, String baseFare) {
    }

    private static final List<Route> SCHEDULE = List.of(
            new Route("XX101", "IST", "LHR", LocalTime.of(6, 45), Duration.ofMinutes(245), "A321neo", "189.00"),
            new Route("XX105", "IST", "LHR", LocalTime.of(14, 10), Duration.ofMinutes(245), "A321neo", "209.00"),
            new Route("XX121", "IST", "FRA", LocalTime.of(7, 30), Duration.ofMinutes(190), "A321neo", "159.00"),
            new Route("XX201", "IST", "ESB", LocalTime.of(5, 15), Duration.ofMinutes(70), "A321neo", "49.00"),
            new Route("XX301", "SAW", "AYT", LocalTime.of(9, 0), Duration.ofMinutes(75), "A321neo", "45.00"),
            new Route("XX001", "IST", "JFK", LocalTime.of(10, 20), Duration.ofMinutes(640), "B787-9", "549.00"));

    private final FlightRepository flights;
    private final Clock clock;

    public DataSeeder(FlightRepository flights, Clock clock) {
        this.flights = flights;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (flights.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        for (int day = 1; day <= DAYS; day++) {
            LocalDate date = today.plusDays(day);
            for (Route route : SCHEDULE) {
                Flight flight = new Flight(route.flightNumber(), route.origin(), route.destination(),
                        date.atTime(route.departureUtc()).toInstant(ZoneOffset.UTC), route.blockTime(),
                        route.aircraftType(), new BigDecimal(route.baseFare()));
                SeatLayouts.apply(flight);
                flights.save(flight);
            }
        }
        log.info("Seeded {} demo flights for {} to {}", DAYS * SCHEDULE.size(), today.plusDays(1), today.plusDays(DAYS));
    }

    /** Cabin layouts per aircraft type. */
    public static final class SeatLayouts {

        private SeatLayouts() {
        }

        public static void apply(Flight flight) {
            if (flight.getAircraftType().startsWith("B787")) {
                addRows(flight, 1, 5, "ADGK", CabinClass.BUSINESS);     // 1-2-1
                addRows(flight, 10, 40, "ABCDEFHJK", CabinClass.ECONOMY); // 3-3-3
            } else {
                addRows(flight, 1, 2, "ACDF", CabinClass.BUSINESS);       // 2-2
                addRows(flight, 3, 25, "ABCDEF", CabinClass.ECONOMY);     // 3-3
            }
        }

        private static void addRows(Flight flight, int firstRow, int lastRow, String letters, CabinClass cabin) {
            for (int row = firstRow; row <= lastRow; row++) {
                for (char letter : letters.toCharArray()) {
                    flight.addSeat(row + String.valueOf(letter), cabin);
                }
            }
        }
    }
}
