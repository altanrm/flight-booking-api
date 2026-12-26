package com.altanarmagan.flightbooking.web.dto;

import com.altanarmagan.flightbooking.domain.CabinClass;
import java.math.BigDecimal;
import java.util.List;

public record SeatMap(Long flightId, String flightNumber, long availableSeats, String currency, List<SeatView> seats) {

    public record SeatView(String seatNumber, CabinClass cabinClass, boolean available, BigDecimal price) {
    }
}
