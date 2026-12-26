package com.altanarmagan.flightbooking.repository;

import com.altanarmagan.flightbooking.domain.Seat;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    List<Seat> findByFlightIdOrderById(Long flightId);

    /**
     * Loads a seat with a database row lock (SELECT ... FOR UPDATE). A second transaction trying
     * to book the same seat waits here until the first one commits, then sees the seat as taken.
     * Only the seat row is locked, so other seats on the same flight can be booked in parallel.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "5000"))
    @Query("select s from Seat s where s.flight.id = :flightId and s.seatNumber = :seatNumber")
    Optional<Seat> findForUpdate(@Param("flightId") Long flightId, @Param("seatNumber") String seatNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "5000"))
    @Query("select s from Seat s where s.id = :id")
    Optional<Seat> findByIdForUpdate(@Param("id") Long id);

    @Query("select s.flight.id, count(s) from Seat s where s.flight.id in :flightIds and s.available = true group by s.flight.id")
    List<Object[]> countAvailableByFlight(@Param("flightIds") List<Long> flightIds);
}
