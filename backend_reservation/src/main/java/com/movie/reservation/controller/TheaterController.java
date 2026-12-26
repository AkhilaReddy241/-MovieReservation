
package com.movie.reservation.controller;

import com.movie.reservation.entity.Theater;
import com.movie.reservation.service.TheaterService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/theaters")
@CrossOrigin(origins = "https://movie-reservation-mu.vercel.app")
public class TheaterController {

    private final TheaterService theaterService;

    public TheaterController(TheaterService theaterService) {
        this.theaterService = theaterService;
    }

    @GetMapping
    public List<Theater> getAllTheaters() {
        return theaterService.getAllTheaters();
    }

    @GetMapping("/{id}")
    public Theater getTheaterById(@PathVariable Long id) {
        return theaterService.getTheaterById(id);
    }

    @PostMapping
    public Theater addTheater(@RequestBody Theater theater) {
        return theaterService.addTheater(theater);
    }

    @PutMapping("/{id}")
    public Theater updateTheater(
            @PathVariable Long id,
            @RequestBody Theater theater) {
        return theaterService.updateTheater(id, theater);
    }

    @DeleteMapping("/{id}")
    public String deleteTheater(@PathVariable Long id) {
        theaterService.deleteTheater(id);
        return "Theater deleted successfully";
    }
}
