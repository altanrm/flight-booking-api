package com.altanarmagan.flightbooking.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

@Entity
@Table(name = "seats", uniqueConstraints = @UniqueConstraint(name = "uk_seat_per_flight", columnNames = {"flight_id", "seatNumber"}))
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flight_id")
    private Flight flight;

    @Column(nullable = false, length = 4)
    private String seatNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CabinClass cabinClass;

    @Column(nullable = false)
    private boolean available = true;

    protected Seat() {
        // for JPA
    }

    Seat(Flight flight, String seatNumber, CabinClass cabinClass) {
        this.flight = flight;
        this.seatNumber = seatNumber;
        this.cabinClass = cabinClass;
    }

    /** Marks the seat as taken. Callers must hold a lock on the row (see SeatRepository). */
    public void reserve() {
        if (!available) {
            throw new IllegalStateException("seat " + seatNumber + " is already taken");
        }
        available = false;
    }

    public void release() {
        available = true;
    }

    public BigDecimal price() {
        return cabinClass.priceFor(flight.getBaseFare());
    }

    public Long getId() {
        return id;
    }

    public Flight getFlight() {
        return flight;
    }

    public String getSeatNumber() {
        return seatNumber;
    }

    public CabinClass getCabinClass() {
        return cabinClass;
    }

    public boolean isAvailable() {
        return available;
    }
}
