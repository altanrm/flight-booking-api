package com.altanarmagan.flightbooking.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BookingRequest(
        @NotNull @Schema(example = "1") Long flightId,
        @NotBlank @Pattern(regexp = "^[1-9][0-9]?[A-Ka-k]$", message = "must look like 12A (row number + seat letter)")
        @Schema(example = "12A") String seatNumber,
        @NotNull @Valid PassengerDetails passenger) {

    public record PassengerDetails(
            @NotBlank @Size(max = 50) @Schema(example = "Ayse") String firstName,
            @NotBlank @Size(max = 50) @Schema(example = "Yilmaz") String lastName,
            @NotBlank @Email @Size(max = 120) @Schema(example = "ayse.yilmaz@example.com") String email) {
    }
}
