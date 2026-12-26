
package com.movie.reservation.service;

import com.movie.reservation.entity.Theater;
import com.movie.reservation.repository.TheaterRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TheaterService {

    private final TheaterRepository theaterRepository;

    public TheaterService(TheaterRepository theaterRepository) {
        this.theaterRepository = theaterRepository;
    }

    public List<Theater> getAllTheaters() {
        return theaterRepository.findAll();
    }

    public Theater getTheaterById(Long id) {
        return theaterRepository.findById(id)
                .orElseThrow(() ->
                    new RuntimeException("Theater not found with ID: " + id));
    }

    public Theater addTheater(Theater theater) {
        return theaterRepository.save(theater);
    }

    public Theater updateTheater(Long id, Theater updatedTheater) {
        Theater theater = getTheaterById(id);

        theater.setName(updatedTheater.getName());
        theater.setLocation(updatedTheater.getLocation());
        theater.setAddress(updatedTheater.getAddress());
        theater.setContactNumber(updatedTheater.getContactNumber());

        return theaterRepository.save(theater);
    }

    public void deleteTheater(Long id) {
        Theater theater = getTheaterById(id);
        theaterRepository.delete(theater);
    }
}
