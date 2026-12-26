
package com.movie.reservation.dto;

import java.time.LocalDateTime;
import java.util.List;

public record BookingResponse(
    Long id,
    String status,
    Integer totalSeats,
    Double ticketPrice,
    Double subtotal,
    Double discountAmount,
    Double totalAmount,
    List<String> seatNumbers,
    LocalDateTime bookingDate,
    String customerName,
    String email,
    String phoneNumber,
    String movieTitle,
    LocalDateTime showtimeStartTime,

    Long theaterId,
    String theaterName,
    String theaterLocation,
    String theaterAddress,

    String paymentMethod,
    String paymentStatus,
    String paymentReference
) {
}
