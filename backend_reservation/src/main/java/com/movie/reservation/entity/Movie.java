
package com.movie.reservation.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "movies")
public class Movie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String language;
    private String genre;
    private Integer durationMinutes;

    @Column(nullable = false)
    private Double price = 150.0;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(length = 500)
    private String imageUrl;

    public Movie() {}

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getLanguage() { return language; }
    public String getGenre() { return genre; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public Double getPrice() { return price; }
    public LocalDateTime getStartTime() { return startTime; }
    public String getImageUrl() { return imageUrl; }

    public void setId(Long id) { this.id = id; }
    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setLanguage(String language) { this.language = language; }
    public void setGenre(String genre) { this.genre = genre; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public void setPrice(Double price) { this.price = price; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
}
