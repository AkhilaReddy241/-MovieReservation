
package com.movie.reservation.config;

import com.movie.reservation.entity.Movie;
import com.movie.reservation.entity.Showtime;
import com.movie.reservation.entity.ShowtimeSeat;
import com.movie.reservation.entity.Theater;

import com.movie.reservation.repository.MovieRepository;
import com.movie.reservation.repository.ShowtimeRepository;
import com.movie.reservation.repository.ShowtimeSeatRepository;
import com.movie.reservation.repository.TheaterRepository;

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
            ShowtimeSeatRepository seatRepository,
            TheaterRepository theaterRepository) {

        return args -> {

            // Create default theaters only if none exist.
            if (theaterRepository.count() == 0) {

                theaterRepository.saveAll(List.of(
                    new Theater(
                        "PVR Cinemas",
                        "Hyderabad",
                        "Inorbit Mall, Madhapur, Hyderabad",
                        "9000000001"
                    ),
                    new Theater(
                        "INOX Movies",
                        "Hyderabad",
                        "Gachibowli, Hyderabad",
                        "9000000002"
                    ),
                    new Theater(
                        "Asian Cinemas",
                        "Hyderabad",
                        "Kukatpally, Hyderabad",
                        "9000000003"
                    )
                ));

                System.out.println("Default theaters created successfully.");
            }

            List<Theater> theaters = theaterRepository.findAll();

            if (theaters.isEmpty()) {
                System.out.println("No theaters available. Showtimes were not initialized.");
                return;
            }

            List<LocalTime> slots = List.of(
                LocalTime.of(10, 0),
                LocalTime.of(13, 30),
                LocalTime.of(18, 30),
                LocalTime.of(21, 30)
            );

            ZoneId zone = ZoneId.of("Asia/Kolkata");

            LocalDate today = LocalDate.now(zone);

            for (Movie movie : movieRepository.findAll()) {

                for (int day = 0; day < 7; day++) {

                    LocalDate date = today.plusDays(day);

                    for (int slotIndex = 0; slotIndex < slots.size(); slotIndex++) {

                        LocalTime slot = slots.get(slotIndex);

                        LocalDateTime startTime =
                            LocalDateTime.of(date, slot);

                        if (!startTime.isAfter(LocalDateTime.now(zone))) {
                            continue;
                        }

                        if (showtimeRepository.existsByMovieIdAndStartTime(
                                movie.getId(), startTime)) {
                            continue;
                        }

                        // Distribute showtimes across available theaters.
                        Theater theater =
                            theaters.get(slotIndex % theaters.size());

                        Showtime showtime = new Showtime();

                        showtime.setMovie(movie);
                        showtime.setTheater(theater);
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

            System.out.println("Theater and showtime schedule initialized successfully.");
        };
    }
}
