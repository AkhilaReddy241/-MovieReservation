package com.movie.reservation.config;

import com.movie.reservation.entity.Movie;
import com.movie.reservation.entity.Showtime;
import com.movie.reservation.entity.ShowtimeSeat;
import com.movie.reservation.repository.MovieRepository;
import com.movie.reservation.repository.ShowtimeRepository;
import com.movie.reservation.repository.ShowtimeSeatRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

@Configuration
public class ShowtimeInitializer {

    @Bean
    CommandLineRunner initializeShowtimes(
            MovieRepository movieRepository,
            ShowtimeRepository showtimeRepository,
            ShowtimeSeatRepository seatRepository) {

        return args -> {

            List<LocalTime> slots = List.of(
                LocalTime.of(10, 0),
                LocalTime.of(13, 30),
                LocalTime.of(18, 30),
                LocalTime.of(21, 30)
            );

            LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));

            for (Movie movie : movieRepository.findAll()) {

                for (int day = 0; day < 7; day++) {

                    LocalDate date = today.plusDays(day);

                    for (LocalTime slot : slots) {

                        LocalDateTime startTime =
                                LocalDateTime.of(date, slot);

                        if (!startTime.isAfter(LocalDateTime.now(
                                ZoneId.of("Asia/Kolkata")))) {
                            continue;
                        }

                        if (showtimeRepository.existsByMovieIdAndStartTime(
                                movie.getId(), startTime)) {
                            continue;
                        }

                        Showtime showtime = new Showtime();
                        showtime.setMovie(movie);
                        showtime.setStartTime(startTime);

                        showtime = showtimeRepository.saveAndFlush(showtime);

                        for (int seatNumber = 1; seatNumber <= 60; seatNumber++) {

                            ShowtimeSeat seat = new ShowtimeSeat();
                            seat.setShowtime(showtime);
                            seat.setSeatNumber("A" + seatNumber);
                            seat.setStatus("AVAILABLE");

                            seatRepository.save(seat);
                        }
                    }
                }
            }

            System.out.println("Showtime schedule initialized successfully.");
        };
    }
}