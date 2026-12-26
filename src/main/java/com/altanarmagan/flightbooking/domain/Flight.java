package com.altanarmagan.flightbooking.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** One scheduled departure. All times are UTC, as in airline operations systems. */
@Entity
@Table(name = "flights", indexes = @Index(name = "idx_flight_route_time", columnList = "origin, destination, departureTime"))
public class Flight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 8)
    private String flightNumber;

    @Column(nullable = false, length = 3)
    private String origin;

    @Column(nullable = false, length = 3)
    private String destination;

    @Column(nullable = false)
    private Instant departureTime;

    @Column(nullable = false)
    private Instant arrivalTime;

    @Column(nullable = false, length = 20)
    private String aircraftType;

    /** Economy fare; other cabins are priced from it (see {@link CabinClass}). */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal baseFare;

    @OneToMany(mappedBy = "flight", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<Seat> seats = new ArrayList<>();

    protected Flight() {
        // for JPA
    }

    public Flight(String flightNumber, String origin, String destination, Instant departureTime,
                  Duration blockTime, String aircraftType, BigDecimal baseFare) {
        if (origin.equals(destination)) {
            throw new IllegalArgumentException("origin and destination must differ");
        }
        this.flightNumber = flightNumber;
        this.origin = origin;
        this.destination = destination;
        this.departureTime = departureTime;
        this.arrivalTime = departureTime.plus(blockTime);
        this.aircraftType = aircraftType;
        this.baseFare = baseFare;
    }

    public Seat addSeat(String seatNumber, CabinClass cabinClass) {
        Seat seat = new Seat(this, seatNumber, cabinClass);
        seats.add(seat);
        return seat;
    }

    public Long getId() {
        return id;
    }

    public String getFlightNumber() {
        return flightNumber;
    }

    public String getOrigin() {
        return origin;
    }

    public String getDestination() {
        return destination;
    }

    public Instant getDepartureTime() {
        return departureTime;
    }

    public Instant getArrivalTime() {
        return arrivalTime;
    }

    public String getAircraftType() {
        return aircraftType;
    }

    public BigDecimal getBaseFare() {
        return baseFare;
    }

    public List<Seat> getSeats() {
        return seats;
    }
}
