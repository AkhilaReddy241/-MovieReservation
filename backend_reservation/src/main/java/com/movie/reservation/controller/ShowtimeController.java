
package com.movie.reservation.controller;

import com.movie.reservation.dto.ShowtimeResponse;
import com.movie.reservation.entity.Showtime;
import com.movie.reservation.service.ShowtimeService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/showtimes")
@CrossOrigin(origins = "https://movie-reservation-mu.vercel.app")
public class ShowtimeController {

    private final ShowtimeService showtimeService;

    public ShowtimeController(ShowtimeService showtimeService) {
        this.showtimeService = showtimeService;
    }

    @GetMapping("/movie/{movieId}")
    public List<ShowtimeResponse> getShowtimes(
            @PathVariable Long movieId) {
        return showtimeService.getShowtimes(movieId);
    }

    @PutMapping("/{showtimeId}/theater/{theaterId}")
    public Showtime assignTheater(
            @PathVariable Long showtimeId,
            @PathVariable Long theaterId) {
        return showtimeService.assignTheater(showtimeId, theaterId);
    }
}
