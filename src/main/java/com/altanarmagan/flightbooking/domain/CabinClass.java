package com.altanarmagan.flightbooking.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

public enum CabinClass {
    ECONOMY(new BigDecimal("1.00")),
    BUSINESS(new BigDecimal("3.00"));

    private final BigDecimal fareMultiplier;

    CabinClass(BigDecimal fareMultiplier) {
        this.fareMultiplier = fareMultiplier;
    }

    /** Ticket price for this cabin, derived from the flight's base (economy) fare. */
    public BigDecimal priceFor(BigDecimal baseFare) {
        return baseFare.multiply(fareMultiplier).setScale(2, RoundingMode.HALF_UP);
    }
}
