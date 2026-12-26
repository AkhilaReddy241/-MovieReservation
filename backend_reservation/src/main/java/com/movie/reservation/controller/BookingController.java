
package com.movie.reservation.controller;

import com.movie.reservation.dto.BookingRequest;
import com.movie.reservation.dto.BookingResponse;
import com.movie.reservation.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "https://movie-reservation-mu.vercel.app")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/bookings")
    public BookingResponse createBooking(
        @Valid @RequestBody BookingRequest request
    ) {
        return bookingService.createBooking(request);
    }

    @PostMapping("/bookings/{id}/demo-payment")
    public BookingResponse processDemoPayment(
        @PathVariable Long id,
        @RequestBody Map<String, Boolean> request
    ) {
        Boolean success = request.get("success");

        if (success == null) {
            throw new IllegalArgumentException(
                "Demo payment result is required."
            );
        }

        return bookingService.processDemoPayment(id, success);
    }

    @GetMapping("/bookings/{id}")
    public BookingResponse getBooking(@PathVariable Long id) {
        return bookingService.getBooking(id);
    }

    @PutMapping("/bookings/{id}/cancel")
    public BookingResponse cancelBooking(
        @PathVariable Long id,
        @RequestBody Map<String, String> request
    ) {
        return bookingService.cancelBooking(id, request.get("email"));
    }

    @GetMapping("/users/bookings")
    public List<BookingResponse> getUserBookings(
        @RequestParam String email
    ) {
        return bookingService.getBookingsByUser(email);
    }
}
