
package com.movie.reservation.repository;

import com.movie.reservation.entity.ShowtimeSeat;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ShowtimeSeatRepository
        extends JpaRepository<ShowtimeSeat, Long> {

    List<ShowtimeSeat> findByShowtimeIdOrderBySeatNumberAsc(
        Long showtimeId
    );

    @Query(value = """
        SELECT *
        FROM showtime_seats
        WHERE showtime_id = :showtimeId
          AND seat_number IN (:seatNumbers)
        ORDER BY id
        FOR UPDATE
        """, nativeQuery = true)
    List<ShowtimeSeat> lockSelectedSeats(
        @Param("showtimeId") Long showtimeId,
        @Param("seatNumbers") List<String> seatNumbers
    );
}
