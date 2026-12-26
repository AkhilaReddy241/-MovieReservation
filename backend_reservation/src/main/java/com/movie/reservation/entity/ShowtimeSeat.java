
package com.movie.reservation.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "showtime_seats",
    uniqueConstraints = @UniqueConstraint(
        name = "unique_showtime_seat",
        columnNames = {"showtime_id", "seat_number"}
    )
)
public class ShowtimeSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "showtime_id", nullable = false)
    private Showtime showtime;

    @Column(name = "seat_number", nullable = false, length = 10)
    private String seatNumber;

    @Column(nullable = false, length = 20)
    private String status = "AVAILABLE";

    public ShowtimeSeat() {}

    public Long getId() {
        return id;
    }

    public Showtime getShowtime() {
        return showtime;
    }

    public String getSeatNumber() {
        return seatNumber;
    }

    public String getStatus() {
        return status;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setShowtime(Showtime showtime) {
        this.showtime = showtime;
    }

    public void setSeatNumber(String seatNumber) {
        this.seatNumber = seatNumber;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
