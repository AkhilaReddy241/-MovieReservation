
package com.movie.reservation.dto;

public record SeatResponse(
    Long id,
    String seatNumber,
    String status
) {}
