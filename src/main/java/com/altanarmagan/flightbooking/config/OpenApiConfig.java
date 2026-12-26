package com.altanarmagan.flightbooking.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Flight Booking API",
        version = "1.0.0",
        description = "Search flights, view seat maps, book seats and cancel bookings. All times are UTC.",
        license = @License(name = "MIT")))
public class OpenApiConfig {
}
