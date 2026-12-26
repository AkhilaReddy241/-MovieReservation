
package com.movie.reservation.controller;

import com.movie.reservation.dto.ShowtimeSeatResponse;
import com.movie.reservation.service.ShowtimeSeatService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/showtimes")
@CrossOrigin(origins = "https://movie-reservation-mu.vercel.app")
public class ShowtimeSeatController {

    private final ShowtimeSeatService seatService;

    public ShowtimeSeatController(ShowtimeSeatService seatService) {
        this.seatService = seatService;
    }

    @GetMapping("/{showtimeId}/seats")
    public List<ShowtimeSeatResponse> getSeats(
        @PathVariable Long showtimeId
    ) {
        return seatService.getSeats(showtimeId);
    }
}
