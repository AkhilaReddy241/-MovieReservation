
package com.movie.reservation.config;

import com.movie.reservation.entity.Movie;
import com.movie.reservation.service.MovieService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.util.List;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initializeMovies(MovieService movieService) {
        return args -> {

            if (!movieService.getAllMovies().isEmpty()) {
                return;
            }

            List<Movie> movies = List.of(
                createMovie(
                    "The Space Adventure",
                    "An exciting journey beyond Earth.",
                    "English",
                    "Science Fiction",
                    140,
                    LocalDateTime.now().plusDays(1)
                ),
                createMovie(
                    "The Mystery Case",
                    "A detective investigates a mysterious case.",
                    "English",
                    "Thriller",
                    125,
                    LocalDateTime.now().plusDays(2)
                ),
                createMovie(
                    "The Great Journey",
                    "A family adventure filled with surprises.",
                    "Hindi",
                    "Adventure",
                    130,
                    LocalDateTime.now().plusDays(3)
                )
            );

            movies.forEach(movieService::addMovie);
        };
    }

    private Movie createMovie(
        String title,
        String description,
        String language,
        String genre,
        int duration,
        LocalDateTime startTime
    ) {
        Movie movie = new Movie();
        movie.setTitle(title);
        movie.setDescription(description);
        movie.setLanguage(language);
        movie.setGenre(genre);
        movie.setDurationMinutes(duration);
        movie.setPrice(150.0);
        movie.setStartTime(startTime);
        return movie;
    }
}
