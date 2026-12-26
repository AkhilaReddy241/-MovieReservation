
package com.movie.reservation.service;

import com.movie.reservation.dto.ShowtimeResponse;
import com.movie.reservation.repository.MovieRepository;
import com.movie.reservation.repository.ShowtimeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ShowtimeService {

    private final MovieRepository movieRepository;
    private final ShowtimeRepository showtimeRepository;

    public ShowtimeService(
        MovieRepository movieRepository,
        ShowtimeRepository showtimeRepository
    ) {
        this.movieRepository = movieRepository;
        this.showtimeRepository = showtimeRepository;
    }

    @Transactional(readOnly = true)
    public List<ShowtimeResponse> getShowtimes(Long movieId) {

        if (!movieRepository.existsById(movieId)) {
            throw new IllegalArgumentException("Movie not found.");
        }

        return showtimeRepository
            .findByMovieIdOrderByStartTimeAsc(movieId)
            .stream()
            .map(showtime -> new ShowtimeResponse(
                showtime.getId(),
                showtime.getMovie().getId(),
                showtime.getMovie().getTitle(),
                showtime.getStartTime(),
                showtime.getMovie().getPrice()
            ))
            .toList();
    }
}
