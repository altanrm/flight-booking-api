package com.altanarmagan.flightbooking.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record Passenger(
        @Column(name = "passenger_first_name", nullable = false, length = 50) String firstName,
        @Column(name = "passenger_last_name", nullable = false, length = 50) String lastName,
        @Column(name = "passenger_email", nullable = false, length = 120) String email) {
}
