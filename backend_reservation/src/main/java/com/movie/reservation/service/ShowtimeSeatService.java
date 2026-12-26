
package com.movie.reservation.service;

import com.movie.reservation.dto.ShowtimeSeatResponse;
import com.movie.reservation.repository.ShowtimeRepository;
import com.movie.reservation.repository.ShowtimeSeatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ShowtimeSeatService {

    private final ShowtimeRepository showtimeRepository;
    private final ShowtimeSeatRepository seatRepository;

    public ShowtimeSeatService(
        ShowtimeRepository showtimeRepository,
        ShowtimeSeatRepository seatRepository
    ) {
        this.showtimeRepository = showtimeRepository;
        this.seatRepository = seatRepository;
    }

    @Transactional(readOnly = true)
    public List<ShowtimeSeatResponse> getSeats(Long showtimeId) {

        if (!showtimeRepository.existsById(showtimeId)) {
            throw new IllegalArgumentException("Showtime not found.");
        }

        return seatRepository
            .findByShowtimeIdOrderBySeatNumberAsc(showtimeId)
            .stream()
            .map(seat -> new ShowtimeSeatResponse(
                seat.getId(),
                seat.getSeatNumber(),
                seat.getStatus()
            ))
            .toList();
    }
}

