
package com.movie.reservation.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "seats",
    uniqueConstraints = @UniqueConstraint(
        name = "unique_movie_seat",
        columnNames = {"movie_id", "seat_number"}
    )
)
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "movie_id", nullable = false)
    private Movie movie;

    @Column(name = "seat_number", nullable = false, length = 10)
    private String seatNumber;

    @Column(nullable = false, length = 20)
    private String status = "AVAILABLE";

    public Seat() {}

    public Long getId() { return id; }
    public Movie getMovie() { return movie; }
    public String getSeatNumber() { return seatNumber; }
    public String getStatus() { return status; }

    public void setId(Long id) { this.id = id; }
    public void setMovie(Movie movie) { this.movie = movie; }
    public void setSeatNumber(String seatNumber) { this.seatNumber = seatNumber; }
    public void setStatus(String status) { this.status = status; }
}
