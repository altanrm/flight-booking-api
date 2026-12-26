package com.altanarmagan.flightbooking.web;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.altanarmagan.flightbooking.domain.Flight;
import com.altanarmagan.flightbooking.support.IntegrationTest;
import com.altanarmagan.flightbooking.support.TestFlights;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class FlightControllerTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    TestFlights testFlights;

    private Flight morning;

    @BeforeEach
    void setUp() {
        testFlights.create("XX105", "IST", "LHR", Instant.parse("2027-07-10T14:10:00Z"));
        morning = testFlights.create("XX101", "IST", "LHR", Instant.parse("2027-07-10T06:45:00Z"));
        testFlights.create("XX121", "IST", "FRA", Instant.parse("2027-07-10T07:30:00Z"));
        testFlights.create("XX107", "IST", "LHR", Instant.parse("2027-07-11T06:45:00Z"));
    }

    @AfterEach
    void tearDown() {
        testFlights.deleteAll();
    }

    @Test
    void searchReturnsTheRouteForThatDayInDepartureOrder() throws Exception {
        mvc.perform(get("/api/flights").param("origin", "ist").param("destination", "LHR").param("date", "2027-07-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].flightNumber").value("XX101"))
                .andExpect(jsonPath("$[1].flightNumber").value("XX105"))
                .andExpect(jsonPath("$[0].availableSeats").value(14))
                .andExpect(jsonPath("$[0].fares.ECONOMY").value(100.00))
                .andExpect(jsonPath("$[0].fares.BUSINESS").value(300.00))
                .andExpect(jsonPath("$[0].currency").value("EUR"))
                .andExpect(jsonPath("$[0].bookable").value(true));
    }

    @Test
    void searchWithoutResultsReturnsAnEmptyList() throws Exception {
        mvc.perform(get("/api/flights").param("origin", "SAW").param("destination", "AYT").param("date", "2027-07-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void invalidSearchParametersAreReported() throws Exception {
        mvc.perform(get("/api/flights").param("origin", "ISTX").param("destination", "LHR").param("date", "2027-07-10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.origin").value("must be a 3-letter airport code"));

        mvc.perform(get("/api/flights").param("origin", "IST").param("destination", "LHR").param("date", "next week"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void seatMapListsEverySeatWithPrice() throws Exception {
        mvc.perform(get("/api/flights/{id}/seats", morning.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flightNumber").value("XX101"))
                .andExpect(jsonPath("$.availableSeats").value(14))
                .andExpect(jsonPath("$.seats", hasSize(14)))
                .andExpect(jsonPath("$.seats[0].seatNumber").value("1A"))
                .andExpect(jsonPath("$.seats[0].cabinClass").value("BUSINESS"))
                .andExpect(jsonPath("$.seats[0].price").value(300.00));
    }

    @Test
    void unknownFlightIs404WithProblemDetails() throws Exception {
        mvc.perform(get("/api/flights/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"))
                .andExpect(jsonPath("$.detail").value("Flight 999999 not found"))
                .andExpect(jsonPath("$.status").value(404));
    }
}
