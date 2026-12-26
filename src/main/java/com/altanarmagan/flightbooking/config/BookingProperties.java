package com.altanarmagan.flightbooking.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Business rules that operations may want to change without a code change (see application.yml).
 *
 * @param closesBeforeDeparture new bookings are refused this long before departure
 * @param cancellationDeadline  cancellations are refused this long before departure
 * @param currency              currency of all fares
 */
@ConfigurationProperties(prefix = "booking")
public record BookingProperties(
        @DefaultValue("60m") Duration closesBeforeDeparture,
        @DefaultValue("24h") Duration cancellationDeadline,
        @DefaultValue("EUR") String currency) {
}
