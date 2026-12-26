
package com.movie.reservation.service;

import com.movie.reservation.dto.SeatResponse;
import com.movie.reservation.entity.Movie;
import com.movie.reservation.entity.Seat;
import com.movie.reservation.entity.Showtime;
import com.movie.reservation.entity.ShowtimeSeat;
import com.movie.reservation.repository.MovieRepository;
import com.movie.reservation.repository.SeatRepository;
import com.movie.reservation.repository.ShowtimeRepository;
import com.movie.reservation.repository.ShowtimeSeatRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class MovieService {

    private final MovieRepository movieRepository;
    private final SeatRepository seatRepository;
    private final ShowtimeRepository showtimeRepository;
    private final ShowtimeSeatRepository showtimeSeatRepository;

    public MovieService(
        MovieRepository movieRepository,
        SeatRepository seatRepository,
        ShowtimeRepository showtimeRepository,
        ShowtimeSeatRepository showtimeSeatRepository
    ) {
        this.movieRepository = movieRepository;
        this.seatRepository = seatRepository;
        this.showtimeRepository = showtimeRepository;
        this.showtimeSeatRepository = showtimeSeatRepository;
    }

    public List<Movie> getAllMovies() {
        return movieRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<SeatResponse> getSeats(Long movieId) {

        if (!movieRepository.existsById(movieId)) {
            throw new IllegalArgumentException("Movie not found.");
        }

        return seatRepository.findByMovieIdOrderBySeatNumberAsc(movieId)
            .stream()
            .map(seat -> new SeatResponse(
                seat.getId(),
                seat.getSeatNumber(),
                seat.getStatus()
            ))
            .toList();
    }

    @Transactional
    public Movie addMovie(Movie movie) {

        if (movie.getTitle() == null || movie.getTitle().isBlank()) {
            throw new IllegalArgumentException("Movie title is required.");
        }

        if (movie.getStartTime() == null) {
            throw new IllegalArgumentException("Movie start time is required.");
        }

        if (movie.getPrice() == null || movie.getPrice() <= 0) {
            movie.setPrice(150.0);
        }

        Movie saved = movieRepository.save(movie);

        // Keep old seats for backward compatibility
        for (int i = 1; i <= 20; i++) {
            Seat seat = new Seat();
            seat.setMovie(saved);
            seat.setSeatNumber("A" + i);
            seat.setStatus("AVAILABLE");
            seatRepository.save(seat);
        }

        // Create new showtimes
        List<LocalTime> slots = List.of(
            LocalTime.of(10, 0),
            LocalTime.of(13, 30),
            LocalTime.of(18, 30),
            LocalTime.of(21, 30)
        );

        ZoneId zone = ZoneId.of("Asia/Kolkata");
        LocalDate today = LocalDate.now(zone);

        for (int day = 0; day < 7; day++) {

            LocalDate date = today.plusDays(day);

            for (LocalTime slot : slots) {

                LocalDateTime startTime = LocalDateTime.of(date, slot);

                if (!startTime.isAfter(LocalDateTime.now(zone))) {
                    continue;
                }

                Showtime showtime = new Showtime();
                showtime.setMovie(saved);
                showtime.setStartTime(startTime);

                showtime = showtimeRepository.saveAndFlush(showtime);

                for (int i = 1; i <= 60; i++) {

                    ShowtimeSeat showtimeSeat = new ShowtimeSeat();
                    showtimeSeat.setShowtime(showtime);
                    showtimeSeat.setSeatNumber("A" + i);
                    showtimeSeat.setStatus("AVAILABLE");

                    showtimeSeatRepository.save(showtimeSeat);
                }
            }
        }

        return saved;
    }
}
