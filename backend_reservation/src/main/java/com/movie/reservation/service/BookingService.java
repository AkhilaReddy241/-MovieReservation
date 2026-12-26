
package com.movie.reservation.service;

import com.movie.reservation.dto.BookingRequest;
import com.movie.reservation.dto.BookingResponse;
import com.movie.reservation.entity.*;
import com.movie.reservation.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final MovieRepository movieRepository;
    private final SeatRepository seatRepository;
    private final ShowtimeRepository showtimeRepository;
    private final ShowtimeSeatRepository showtimeSeatRepository;

    public BookingService(
        BookingRepository bookingRepository,
        UserRepository userRepository,
        MovieRepository movieRepository,
        SeatRepository seatRepository,
        ShowtimeRepository showtimeRepository,
        ShowtimeSeatRepository showtimeSeatRepository
    ) {
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.movieRepository = movieRepository;
        this.seatRepository = seatRepository;
        this.showtimeRepository = showtimeRepository;
        this.showtimeSeatRepository = showtimeSeatRepository;
    }

    // STEP 1: Create a pending booking and temporarily hold seats
    @Transactional
    public BookingResponse createBooking(BookingRequest request) {

        if (request.seatNumbers() == null
                || request.seatNumbers().isEmpty()) {
            throw new IllegalArgumentException("Select at least one seat.");
        }

        if (request.seatNumbers().size() > 6) {
            throw new IllegalArgumentException("Maximum 6 seats allowed.");
        }

        if (request.seatNumbers().stream().distinct().count()
                != request.seatNumbers().size()) {
            throw new IllegalArgumentException("Duplicate seats are not allowed.");
        }

        if (request.paymentMethod() == null
                || request.paymentMethod().isBlank()) {
            throw new IllegalArgumentException("Select a demo payment method.");
        }

        if (request.idempotencyKey() == null
                || request.idempotencyKey().isBlank()) {
            throw new IllegalArgumentException("Request key is required.");
        }

        var existing = bookingRepository.findByIdempotencyKey(
            request.idempotencyKey()
        );

        if (existing.isPresent()) {

            Booking previous = existing.get();

            List<String> previousSeats = new ArrayList<>();

            previous.getSeats().forEach(
                seat -> previousSeats.add(seat.getSeatNumber())
            );

            previous.getShowtimeSeats().forEach(
                seat -> previousSeats.add(seat.getSeatNumber())
            );

            if (!previous.getUser().getEmail().equalsIgnoreCase(request.email())
                    || !previousSeats.stream().sorted().toList()
                    .equals(request.seatNumbers().stream().sorted().toList())
                    || (previous.getShowtime() == null
                        ? request.showtimeId() != null
                        : !previous.getShowtime().getId().equals(request.showtimeId()))) {

                throw new IllegalArgumentException(
                    "This request key was already used for another booking."
                );
            }

            return toResponse(previous);
        }

        Movie movie = movieRepository.findById(request.movieId())
            .orElseThrow(() -> new IllegalArgumentException("Movie not found."));

        User user = userRepository.findByEmailIgnoreCase(request.email())
            .orElseGet(() -> {
                User newUser = new User();
                newUser.setName(request.name().trim());
                newUser.setEmail(request.email().trim().toLowerCase());
                return userRepository.save(newUser);
            });

        double price = movie.getPrice() == null ? 150.0 : movie.getPrice();

        double subtotal = request.seatNumbers().size() * price;

        double discount = request.seatNumbers().size() >= 4
                ? subtotal * 0.15 : 0.0;

        subtotal = Math.round(subtotal * 100.0) / 100.0;
        discount = Math.round(discount * 100.0) / 100.0;

        double total = Math.round((subtotal - discount) * 100.0) / 100.0;

        Booking booking = new Booking();

        booking.setUser(user);
        booking.setPhoneNumber(request.phoneNumber());
        booking.setBookingDate(LocalDateTime.now());
        booking.setTotalSeats(request.seatNumbers().size());

        booking.setTicketPrice(price);
        booking.setDiscountAmount(discount);
        booking.setTotalAmount(total);

        booking.setPaymentMethod(request.paymentMethod());
        booking.setPaymentStatus("PENDING");
        booking.setPaymentReference(null);

        booking.setStatus("PENDING_PAYMENT");
        booking.setIdempotencyKey(request.idempotencyKey());

        // New showtime booking
        if (request.showtimeId() != null) {

            Showtime showtime = showtimeRepository.findById(request.showtimeId())
                .orElseThrow(() ->
                    new IllegalArgumentException("Showtime not found.")
                );

            if (!showtime.getMovie().getId().equals(movie.getId())) {
                throw new IllegalArgumentException(
                    "Selected showtime does not belong to this movie."
                );
            }

            if (!showtime.getStartTime().isAfter(LocalDateTime.now())) {
                throw new IllegalArgumentException(
                    "Booking is closed because this showtime has already started."
                );
            }

            if (showtime.getTheater() == null) {
                throw new IllegalArgumentException(
                    "No theater has been assigned to this showtime."
                );
            }

            List<ShowtimeSeat> selected =
                showtimeSeatRepository.lockSelectedSeats(
                    showtime.getId(),
                    request.seatNumbers()
                );

            if (selected.size() != request.seatNumbers().size()) {
                throw new IllegalArgumentException(
                    "One or more selected seats do not exist."
                );
            }

            if (selected.stream().anyMatch(
                    seat -> !"AVAILABLE".equals(seat.getStatus()))) {
                throw new IllegalStateException(
                    "One or more seats are unavailable. Please select again."
                );
            }

            selected.forEach(seat -> seat.setStatus("HELD"));

            showtimeSeatRepository.saveAll(selected);

            booking.setShowtime(showtime);
            booking.setShowtimeSeats(selected);

        } else {

            // Legacy booking compatibility
            if (!movie.getStartTime().isAfter(LocalDateTime.now())) {
                throw new IllegalArgumentException(
                    "Booking is closed because the movie has already started."
                );
            }

            List<Seat> selected = seatRepository.lockSelectedSeats(
                movie.getId(),
                request.seatNumbers()
            );

            if (selected.size() != request.seatNumbers().size()) {
                throw new IllegalArgumentException(
                    "One or more selected seats do not exist."
                );
            }

            if (selected.stream().anyMatch(
                    seat -> !"AVAILABLE".equals(seat.getStatus()))) {
                throw new IllegalStateException(
                    "One or more seats are unavailable. Please select again."
                );
            }

            selected.forEach(seat -> seat.setStatus("HELD"));

            seatRepository.saveAll(selected);

            booking.setSeats(selected);
        }

        return toResponse(bookingRepository.save(booking));
    }

    // STEP 2: Process the simulated demo payment
    @Transactional
    public BookingResponse processDemoPayment(Long id, boolean success) {

        Booking booking = bookingRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Booking not found."));

        if (!"PENDING_PAYMENT".equals(booking.getStatus())
                || !"PENDING".equals(booking.getPaymentStatus())) {
            throw new IllegalStateException(
                "This booking is not waiting for payment."
            );
        }

        if (success) {

            booking.getSeats().forEach(
                seat -> seat.setStatus("BOOKED")
            );

            seatRepository.saveAll(booking.getSeats());

            booking.getShowtimeSeats().forEach(
                seat -> seat.setStatus("BOOKED")
            );

            showtimeSeatRepository.saveAll(booking.getShowtimeSeats());

            booking.setPaymentStatus("SUCCESS");
            booking.setStatus("CONFIRMED");

            booking.setPaymentReference(
                "DEMO-" + UUID.randomUUID()
                    .toString().substring(0, 12).toUpperCase()
            );

        } else {

            booking.getSeats().forEach(
                seat -> seat.setStatus("AVAILABLE")
            );

            seatRepository.saveAll(booking.getSeats());

            booking.getShowtimeSeats().forEach(
                seat -> seat.setStatus("AVAILABLE")
            );

            showtimeSeatRepository.saveAll(booking.getShowtimeSeats());

            booking.setPaymentStatus("FAILED");
            booking.setStatus("PAYMENT_FAILED");
        }

        return toResponse(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public BookingResponse getBooking(Long id) {

        Booking booking = bookingRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Booking not found."));

        return toResponse(booking);
    }

    @Transactional
    public BookingResponse cancelBooking(Long id, String email) {

        Booking booking = bookingRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Booking not found."));

        if (!booking.getUser().getEmail().equalsIgnoreCase(email)) {
            throw new IllegalArgumentException(
                "This booking does not belong to the supplied email."
            );
        }

        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw new IllegalStateException(
                "Only confirmed bookings can be cancelled."
            );
        }

        booking.setStatus("CANCELLED");

        booking.getSeats().forEach(
            seat -> seat.setStatus("AVAILABLE")
        );

        seatRepository.saveAll(booking.getSeats());

        booking.getShowtimeSeats().forEach(
            seat -> seat.setStatus("AVAILABLE")
        );

        showtimeSeatRepository.saveAll(booking.getShowtimeSeats());

        return toResponse(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getBookingsByUser(String email) {

        return bookingRepository
            .findByUserEmailIgnoreCaseOrderByBookingDateDesc(email)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    // STEP 3: Convert booking entity into response including theater details
    private BookingResponse toResponse(Booking booking) {

        List<String> seatNumbers = new ArrayList<>();

        booking.getSeats().forEach(
            seat -> seatNumbers.add(seat.getSeatNumber())
        );

        booking.getShowtimeSeats().forEach(
            seat -> seatNumbers.add(seat.getSeatNumber())
        );

        Showtime showtime = booking.getShowtime();

        String movieTitle = showtime != null
                ? showtime.getMovie().getTitle()
                : booking.getSeats().isEmpty()
                    ? null
                    : booking.getSeats().get(0).getMovie().getTitle();

        LocalDateTime showtimeStartTime = showtime != null
                ? showtime.getStartTime()
                : null;

        Theater theater = showtime != null
                ? showtime.getTheater()
                : null;

        Long theaterId = theater != null ? theater.getId() : null;

        String theaterName = theater != null
                ? theater.getName() : null;

        String theaterLocation = theater != null
                ? theater.getLocation() : null;

        String theaterAddress = theater != null
                ? theater.getAddress() : null;

        double subtotal = booking.getTotalSeats() * (
            booking.getTicketPrice() == null ? 0.0 : booking.getTicketPrice()
        );

        return new BookingResponse(
            booking.getId(),
            booking.getStatus(),
            booking.getTotalSeats(),
            booking.getTicketPrice(),
            Math.round(subtotal * 100.0) / 100.0,
            booking.getDiscountAmount(),
            booking.getTotalAmount(),
            seatNumbers,
            booking.getBookingDate(),
            booking.getUser().getName(),
            booking.getUser().getEmail(),
            booking.getPhoneNumber(),
            movieTitle,
            showtimeStartTime,
            theaterId,
            theaterName,
            theaterLocation,
            theaterAddress,
            booking.getPaymentMethod(),
            booking.getPaymentStatus(),
            booking.getPaymentReference()
        );
    }
}
