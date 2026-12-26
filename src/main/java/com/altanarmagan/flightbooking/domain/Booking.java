package com.altanarmagan.flightbooking.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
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
import java.math.BigDecimal;
import java.time.Instant;

/** A passenger's reservation of one seat, identified by a six-character booking reference (PNR). */
@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 6)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id")
    private Seat seat;

    @Embedded
    private Passenger passenger;

    /** Price at the moment of booking, so later fare changes do not alter existing tickets. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private BookingStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant cancelledAt;

    protected Booking() {
        // for JPA
    }

    public Booking(String reference, Seat seat, Passenger passenger, Instant createdAt) {
        this.reference = reference;
        this.seat = seat;
        this.passenger = passenger;
        this.price = seat.price();
        this.status = BookingStatus.CONFIRMED;
        this.createdAt = createdAt;
    }

    public void cancel(Instant when) {
        if (status == BookingStatus.CANCELLED) {
            throw new IllegalStateException("booking " + reference + " is already cancelled");
        }
        status = BookingStatus.CANCELLED;
        cancelledAt = when;
        seat.release();
    }

    public Flight getFlight() {
        return seat.getFlight();
    }

    public Long getId() {
        return id;
    }

    public String getReference() {
        return reference;
    }

    public Seat getSeat() {
        return seat;
    }

    public Passenger getPassenger() {
        return passenger;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }
}
