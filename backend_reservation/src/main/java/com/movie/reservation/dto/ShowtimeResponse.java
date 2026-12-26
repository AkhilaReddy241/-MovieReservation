
package com.movie.reservation.dto;

import java.time.LocalDateTime;

public record ShowtimeResponse(
    Long id,
    Long movieId,
    String movieTitle,
    LocalDateTime startTime,
    Double price,
    Long theaterId,
    String theaterName,
    String theaterLocation,
    String theaterAddress
) {}
