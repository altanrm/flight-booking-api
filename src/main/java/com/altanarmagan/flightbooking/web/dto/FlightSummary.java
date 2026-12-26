package com.altanarmagan.flightbooking.web.dto;

import com.altanarmagan.flightbooking.domain.CabinClass;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public record FlightSummary(
        Long id,
        String flightNumber,
        String origin,
        String destination,
        Instant departureTime,
        Instant arrivalTime,
        String aircraftType,
        long availableSeats,
        Map<CabinClass, BigDecimal> fares,
        String currency,
        boolean bookable) {
}
