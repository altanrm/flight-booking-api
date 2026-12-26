package com.altanarmagan.flightbooking.web;

import com.altanarmagan.flightbooking.service.FlightService;
import com.altanarmagan.flightbooking.web.dto.FlightSummary;
import com.altanarmagan.flightbooking.web.dto.SeatMap;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/flights")
@Tag(name = "Flights")
public class FlightController {

    private static final String IATA = "^[A-Za-z]{3}$";

    private final FlightService flightService;

    public FlightController(FlightService flightService) {
        this.flightService = flightService;
    }

    @GetMapping
    @Operation(summary = "Search flights on a route for one day (UTC)")
    public List<FlightSummary> search(
            @RequestParam @Pattern(regexp = IATA, message = "must be a 3-letter airport code") @Parameter(example = "IST") String origin,
            @RequestParam @Pattern(regexp = IATA, message = "must be a 3-letter airport code") @Parameter(example = "LHR") String destination,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return flightService.search(origin.toUpperCase(Locale.ROOT), destination.toUpperCase(Locale.ROOT), date);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one flight")
    public FlightSummary get(@PathVariable Long id) {
        return flightService.getFlight(id);
    }

    @GetMapping("/{id}/seats")
    @Operation(summary = "Seat map with availability and price per seat")
    public SeatMap seats(@PathVariable Long id) {
        return flightService.seatMap(id);
    }
}
