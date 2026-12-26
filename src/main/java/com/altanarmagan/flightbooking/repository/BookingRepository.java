package com.altanarmagan.flightbooking.repository;

import com.altanarmagan.flightbooking.domain.Booking;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @EntityGraph(attributePaths = {"seat", "seat.flight"})
    Optional<Booking> findByReference(String reference);

    boolean existsByReference(String reference);
}
