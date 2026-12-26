package com.altanarmagan.flightbooking.repository;

import com.altanarmagan.flightbooking.domain.Flight;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FlightRepository extends JpaRepository<Flight, Long> {

    List<Flight> findByOriginAndDestinationAndDepartureTimeGreaterThanEqualAndDepartureTimeLessThanOrderByDepartureTime(
            String origin, String destination, Instant from, Instant to);
}
