package com.altanarmagan.flightbooking.web;

import com.altanarmagan.flightbooking.service.BookingService;
import com.altanarmagan.flightbooking.web.dto.BookingRequest;
import com.altanarmagan.flightbooking.web.dto.BookingResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @Operation(summary = "Book a seat", description = "Returns 409 if the seat is taken or booking has closed.")
    public ResponseEntity<BookingResponse> book(@Valid @RequestBody BookingRequest request) {
        BookingResponse booking = bookingService.book(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{reference}").buildAndExpand(booking.reference()).toUri();
        return ResponseEntity.created(location).body(booking);
    }

    @GetMapping("/{reference}")
    @Operation(summary = "Get a booking by its reference")
    public BookingResponse get(@PathVariable String reference) {
        return bookingService.get(reference);
    }

    @PostMapping("/{reference}/cancel")
    @Operation(summary = "Cancel a booking", description = "Frees the seat. Allowed until the cancellation deadline.")
    public BookingResponse cancel(@PathVariable String reference) {
        return bookingService.cancel(reference);
    }
}
