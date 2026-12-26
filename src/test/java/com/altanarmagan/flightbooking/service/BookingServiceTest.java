package com.altanarmagan.flightbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.altanarmagan.flightbooking.domain.BookingStatus;
import com.altanarmagan.flightbooking.domain.CabinClass;
import com.altanarmagan.flightbooking.domain.Flight;
import com.altanarmagan.flightbooking.exception.BookingRuleException;
import com.altanarmagan.flightbooking.exception.NotFoundException;
import com.altanarmagan.flightbooking.exception.SeatUnavailableException;
import com.altanarmagan.flightbooking.repository.BookingRepository;
import com.altanarmagan.flightbooking.support.IntegrationTest;
import com.altanarmagan.flightbooking.support.MutableClock;
import com.altanarmagan.flightbooking.support.TestFlights;
import com.altanarmagan.flightbooking.web.dto.BookingRequest;
import com.altanarmagan.flightbooking.web.dto.BookingResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class BookingServiceTest {

    private static final Instant DEPARTURE = IntegrationTest.NOW.plus(Duration.ofDays(9));

    @Autowired
    BookingService bookingService;
    @Autowired
    FlightService flightService;
    @Autowired
    BookingRepository bookings;
    @Autowired
    TestFlights testFlights;
    @Autowired
    MutableClock clock;

    private Flight flight;

    @BeforeEach
    void setUp() {
        clock.set(IntegrationTest.NOW);
        flight = testFlights.create("XX101", "IST", "LHR", DEPARTURE);
    }

    @AfterEach
    void tearDown() {
        testFlights.deleteAll();
    }

    private BookingRequest request(String seat, String name) {
        return new BookingRequest(flight.getId(), seat,
                new BookingRequest.PassengerDetails(name, "Test", name.toLowerCase() + "@example.com"));
    }

    @Test
    void booksAFreeSeatAtTheCabinPrice() {
        BookingResponse booking = bookingService.book(request("1a", "Ayse"));

        assertThat(booking.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(booking.seatNumber()).isEqualTo("1A");
        assertThat(booking.cabinClass()).isEqualTo(CabinClass.BUSINESS);
        assertThat(booking.price()).isEqualByComparingTo("300.00");
        assertThat(booking.createdAt()).isEqualTo(IntegrationTest.NOW);
        assertThat(flightService.getFlight(flight.getId()).availableSeats()).isEqualTo(13);
    }

    @Test
    void normalisesPassengerDetails() {
        var passenger = new BookingRequest.PassengerDetails("  Ayse ", " Yilmaz", " Ayse.Yilmaz@Example.COM ");
        BookingResponse booking = bookingService.book(new BookingRequest(flight.getId(), "2A", passenger));

        assertThat(booking.passenger().firstName()).isEqualTo("Ayse");
        assertThat(booking.passenger().email()).isEqualTo("ayse.yilmaz@example.com");
    }

    @Test
    void refusesASeatThatIsAlreadyTaken() {
        bookingService.book(request("2A", "Ayse"));

        assertThatThrownBy(() -> bookingService.book(request("2A", "Mehmet")))
                .isInstanceOf(SeatUnavailableException.class)
                .hasMessageContaining("2A");
    }

    @Test
    void reportsUnknownFlightsAndSeats() {
        assertThatThrownBy(() -> bookingService.book(new BookingRequest(999L, "2A",
                new BookingRequest.PassengerDetails("A", "B", "a@b.com"))))
                .isInstanceOf(NotFoundException.class).hasMessage("Flight 999 not found");
        assertThatThrownBy(() -> bookingService.book(request("9F", "Ayse")))
                .isInstanceOf(NotFoundException.class).hasMessage("Seat 9F does not exist on flight XX101");
    }

    @Test
    void bookingClosesOneHourBeforeDeparture() {
        clock.set(DEPARTURE.minus(Duration.ofMinutes(61)));
        bookingService.book(request("2A", "Early"));

        clock.set(DEPARTURE.minus(Duration.ofMinutes(60)));
        assertThatThrownBy(() -> bookingService.book(request("2B", "Late")))
                .isInstanceOf(BookingRuleException.class)
                .hasMessageContaining("closed");
    }

    @Test
    void cancellingFreesTheSeatForSomeoneElse() {
        BookingResponse first = bookingService.book(request("3F", "Ayse"));

        BookingResponse cancelled = bookingService.cancel(first.reference().toLowerCase());

        assertThat(cancelled.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(cancelled.cancelledAt()).isEqualTo(IntegrationTest.NOW);
        assertThat(bookingService.book(request("3F", "Mehmet")).status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(bookingService.get(first.reference()).status()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void cannotCancelTwice() {
        String reference = bookingService.book(request("3F", "Ayse")).reference();
        bookingService.cancel(reference);

        assertThatThrownBy(() -> bookingService.cancel(reference))
                .isInstanceOf(BookingRuleException.class)
                .hasMessageContaining("already cancelled");
    }

    @Test
    void cancellationClosesOneDayBeforeDeparture() {
        String reference = bookingService.book(request("3F", "Ayse")).reference();
        clock.set(DEPARTURE.minus(Duration.ofHours(24)));

        assertThatThrownBy(() -> bookingService.cancel(reference)).isInstanceOf(BookingRuleException.class);
        assertThat(bookingService.get(reference).status()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void parallelRequestsForTheSameSeatProduceExactlyOneBooking() throws Exception {
        List<Throwable> failures = runInParallel(12, i -> request("2C", "Passenger" + i));

        assertThat(failures).hasSize(11).allMatch(SeatUnavailableException.class::isInstance);
        assertThat(bookings.count()).isEqualTo(1);
    }

    @Test
    void differentSeatsOnTheSameFlightCanBeBookedInParallel() throws Exception {
        String[] seats = {"2A", "2B", "2C", "2D", "2E", "2F", "3A", "3B", "3C", "3D", "3E", "3F"};

        List<Throwable> failures = runInParallel(seats.length, i -> request(seats[i], "Passenger" + i));

        assertThat(failures).isEmpty();
        assertThat(flightService.getFlight(flight.getId()).availableSeats()).isEqualTo(2);
    }

    /** Starts all requests at the same moment and returns the exceptions of the ones that failed. */
    private List<Throwable> runInParallel(int threads, java.util.function.IntFunction<BookingRequest> requests)
            throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<BookingResponse>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            BookingRequest request = requests.apply(i);
            Callable<BookingResponse> task = () -> {
                start.await();
                return bookingService.book(request);
            };
            results.add(pool.submit(task));
        }
        start.countDown();
        List<Throwable> failures = new ArrayList<>();
        for (Future<BookingResponse> result : results) {
            try {
                result.get();
            } catch (ExecutionException e) {
                failures.add(e.getCause());
            }
        }
        pool.shutdown();
        return failures;
    }
}
