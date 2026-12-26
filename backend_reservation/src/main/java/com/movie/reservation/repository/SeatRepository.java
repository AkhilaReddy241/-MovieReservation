
package com.movie.reservation.repository;

import com.movie.reservation.entity.Seat;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    List<Seat> findByMovieIdOrderBySeatNumberAsc(Long movieId);

    @Query(value = """
        SELECT *
        FROM seats
        WHERE movie_id = :movieId
          AND seat_number IN (:seatNumbers)
        ORDER BY id
        FOR UPDATE
        """, nativeQuery = true)
    List<Seat> lockSelectedSeats(
        @Param("movieId") Long movieId,
        @Param("seatNumbers") List<String> seatNumbers
    );

    long countByMovieId(Long movieId);
}
