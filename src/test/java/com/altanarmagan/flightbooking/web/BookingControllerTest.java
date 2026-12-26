package com.altanarmagan.flightbooking.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.altanarmagan.flightbooking.domain.Flight;
import com.altanarmagan.flightbooking.support.IntegrationTest;
import com.altanarmagan.flightbooking.support.TestFlights;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class BookingControllerTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    TestFlights testFlights;

    private Flight flight;

    @BeforeEach
    void setUp() {
        flight = testFlights.create("XX101", "IST", "LHR", Instant.parse("2027-07-10T06:45:00Z"));
    }

    @AfterEach
    void tearDown() {
        testFlights.deleteAll();
    }

    private ResultActions book(String seat, String email) throws Exception {
        String body = """
                {"flightId": %d, "seatNumber": "%s",
                 "passenger": {"firstName": "Ayse", "lastName": "Yilmaz", "email": "%s"}}
                """.formatted(flight.getId(), seat, email);
        return mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void bookingReturns201WithLocationOfTheNewBooking() throws Exception {
        var response = book("2A", "ayse@example.com")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.flightNumber").value("XX101"))
                .andExpect(jsonPath("$.seatNumber").value("2A"))
                .andExpect(jsonPath("$.price").value(100.00))
                .andReturn().getResponse();
        String reference = JsonPath.read(response.getContentAsString(), "$.reference");

        assertThat(response.getHeader("Location")).endsWith("/api/bookings/" + reference);
        mvc.perform(get("/api/bookings/{reference}", reference))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passenger.email").value("ayse@example.com"));
    }

    @Test
    void bookingATakenSeatIs409() throws Exception {
        book("2A", "first@example.com").andExpect(status().isCreated());

        book("2A", "second@example.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Seat unavailable"))
                .andExpect(jsonPath("$.detail").value("Seat 2A on flight XX101 is no longer available"));
    }

    @Test
    void invalidBodyListsEveryInvalidField() throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("""
                        {"flightId": 1, "seatNumber": "99Z", "passenger": {"firstName": "", "lastName": "Y", "email": "nope"}}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.seatNumber").exists())
                .andExpect(jsonPath("$.errors['passenger.firstName']").value("must not be blank"))
                .andExpect(jsonPath("$.errors['passenger.email']").value("must be a well-formed email address"));
    }

    @Test
    void cancelReturnsTheCancelledBooking() throws Exception {
        String json = book("3D", "ayse@example.com").andReturn().getResponse().getContentAsString();
        String reference = JsonPath.read(json, "$.reference");

        mvc.perform(post("/api/bookings/{reference}/cancel", reference))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(post("/api/bookings/{reference}/cancel", reference))
                .andExpect(status().isConflict());
    }

    @Test
    void unknownBookingIs404() throws Exception {
        mvc.perform(get("/api/bookings/{reference}", "ZZZZZZ"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Booking ZZZZZZ not found"));
    }
}
