package com.altanarmagan.flightbooking;

import static org.assertj.core.api.Assertions.assertThat;

import com.altanarmagan.flightbooking.repository.FlightRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** Starts the application exactly as configured for local use, including the demo data. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:seeded;DB_CLOSE_DELAY=-1")
class FlightBookingApplicationTests {

    @Autowired
    FlightRepository flights;

    @Test
    void startsWithAWeekOfDemoFlights() {
        assertThat(flights.count()).isEqualTo(42);
    }
}
