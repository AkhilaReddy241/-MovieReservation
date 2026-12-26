
package com.movie.reservation.repository;

import com.movie.reservation.entity.Showtime;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {

    List<Showtime> findByMovieIdOrderByStartTimeAsc(Long movieId);

    List<Showtime> findByTheaterIdOrderByStartTimeAsc(Long theaterId);

    boolean existsByMovieIdAndStartTime(
        Long movieId,
        LocalDateTime startTime
    );
}
