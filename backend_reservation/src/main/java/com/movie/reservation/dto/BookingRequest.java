
package com.movie.reservation.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public record BookingRequest(

    @NotBlank
    String name,

    @NotBlank
    @Email
    String email,

    @NotBlank
    @Pattern(regexp = "^[+]?[0-9]{10,13}$",
             message = "Enter a valid phone number.")
    String phoneNumber,

    @NotNull
    Long movieId,

    Long showtimeId,

    @NotEmpty
    @Size(max = 6)
    List<@NotBlank String> seatNumbers,

    @NotBlank
    String paymentMethod,

    @NotBlank
    String idempotencyKey

) {}
