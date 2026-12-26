
package com.movie.reservation.service;

import com.movie.reservation.dto.ShowtimeResponse;
import com.movie.reservation.entity.Showtime;
import com.movie.reservation.entity.Theater;
import com.movie.reservation.repository.MovieRepository;
import com.movie.reservation.repository.ShowtimeRepository;
import com.movie.reservation.repository.TheaterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ShowtimeService {

    private final MovieRepository movieRepository;
    private final ShowtimeRepository showtimeRepository;
    private final TheaterRepository theaterRepository;

    public ShowtimeService(
            MovieRepository movieRepository,
            ShowtimeRepository showtimeRepository,
            TheaterRepository theaterRepository) {
        this.movieRepository = movieRepository;
        this.showtimeRepository = showtimeRepository;
        this.theaterRepository = theaterRepository;
    }

    @Transactional(readOnly = true)
    public List<ShowtimeResponse> getShowtimes(Long movieId) {

        if (!movieRepository.existsById(movieId)) {
            throw new IllegalArgumentException("Movie not found.");
        }

        return showtimeRepository.findByMovieIdOrderByStartTimeAsc(movieId)
                .stream()
                .map(showtime -> {
                    Theater theater = showtime.getTheater();

                    return new ShowtimeResponse(
                            showtime.getId(),
                            showtime.getMovie().getId(),
                            showtime.getMovie().getTitle(),
                            showtime.getStartTime(),
                            showtime.getMovie().getPrice(),
                            theater != null ? theater.getId() : null,
                            theater != null ? theater.getName() : null,
                            theater != null ? theater.getLocation() : null,
                            theater != null ? theater.getAddress() : null
                    );
                })
                .toList();
    }

    @Transactional
    public Showtime assignTheater(Long showtimeId, Long theaterId) {

        Showtime showtime = showtimeRepository.findById(showtimeId)
                .orElseThrow(() ->
                        new RuntimeException("Showtime not found: " + showtimeId));

        Theater theater = theaterRepository.findById(theaterId)
                .orElseThrow(() ->
                        new RuntimeException("Theater not found: " + theaterId));

        showtime.setTheater(theater);

        return showtimeRepository.save(showtime);
    }
}
