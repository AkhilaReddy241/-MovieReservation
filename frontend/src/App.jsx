
import { useEffect, useState } from 'react'
import axios from 'axios'
import QRCode from 'qrcode'

// Deployed backend URL only
const BACKEND_URL = 'https://movie-reservation-backend-np5u.onrender.com'
const API = `${BACKEND_URL}/api`

const posterImages = [
  'https://images.unsplash.com/photo-1478720568477-152d9b164e26?w=700',
  'https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?w=700',
  'https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=700',
  'https://images.unsplash.com/photo-1440404653325-ab127d49abc1?w=700'
]

function formatDate(value) {
  if (!value) return 'Date not available'

  const date = new Date(value)

  if (Number.isNaN(date.getTime())) return value

  return date.toLocaleDateString('en-IN', {
    weekday: 'short',
    day: 'numeric',
    month: 'long',
    year: 'numeric'
  })
}

function formatTime(value) {
  if (!value) return 'Time not available'

  const date = new Date(value)

  if (Number.isNaN(date.getTime())) return value

  return date.toLocaleTimeString('en-IN', {
    hour: '2-digit',
    minute: '2-digit',
    hour12: true
  })
}

function getDateKey(value) {
  return value?.slice(0, 10)
}

function App() {
  const [movies, setMovies] = useState([])
  const [theaters, setTheaters] = useState([])

  const [selectedMovie, setSelectedMovie] = useState(null)
  const [showtimes, setShowtimes] = useState([])
  const [selectedTheaterId, setSelectedTheaterId] = useState('')
  const [selectedDate, setSelectedDate] = useState('')
  const [selectedShowtime, setSelectedShowtime] = useState(null)

  const [seats, setSeats] = useState([])
  const [selectedSeats, setSelectedSeats] = useState([])

  const [booking, setBooking] = useState(null)
  const [pendingBooking, setPendingBooking] = useState(null)
  const [qrCode, setQrCode] = useState('')

  const [page, setPage] = useState('dashboard')

  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [phoneNumber, setPhoneNumber] = useState('')
  const [paymentMethod, setPaymentMethod] = useState('UPI Demo')

  const [history, setHistory] = useState([])
  const [historyLoaded, setHistoryLoaded] = useState(false)

  const [loading, setLoading] = useState(false)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  const price = selectedShowtime?.price || selectedMovie?.price || 150
  const subtotal = selectedSeats.length * price
  const discount = selectedSeats.length >= 4 ? subtotal * 0.15 : 0
  const total = Math.round((subtotal - discount) * 100) / 100

  useEffect(() => {
    loadMovies()
    loadTheaters()
  }, [])

  // Generate QR code with complete booking and theater information.
  useEffect(() => {
    if (!booking?.id) {
      setQrCode('')
      return
    }

    const qrContent = JSON.stringify({
      bookingId: booking.id,
      customerName: booking.customerName,
      email: booking.email,
      phoneNumber: booking.phoneNumber,
      movie: booking.movieTitle,
      theaterName: booking.theaterName,
      theaterLocation: booking.theaterLocation,
      theaterAddress: booking.theaterAddress,
      showtime: booking.showtimeStartTime,
      seats: booking.seatNumbers,
      totalAmount: booking.totalAmount,
      status: booking.status,
      paymentStatus: booking.paymentStatus,
      paymentReference: booking.paymentReference
    })

    QRCode.toDataURL(qrContent, {
      width: 250,
      margin: 2,
      errorCorrectionLevel: 'H'
    })
      .then(setQrCode)
      .catch(() => setQrCode(''))
  }, [booking])

  // Load all movies.
  async function loadMovies() {
    try {
      setLoading(true)

      const response = await axios.get(`${API}/movies`)

      setMovies(Array.isArray(response.data) ? response.data : [])
      setError('')
    } catch (err) {
      console.error('Movie loading error:', err)

      setError(
        'Unable to load movies. Please check whether the backend is running.'
      )
    } finally {
      setLoading(false)
    }
  }

  // Load all theaters.
  async function loadTheaters() {
    try {
      const response = await axios.get(`${API}/theaters`)

      setTheaters(Array.isArray(response.data) ? response.data : [])
    } catch (err) {
      console.error('Theater loading error:', err)
      setError('Unable to load theaters. Please try again.')
    }
  }

  // Open a movie and load its assigned theaters and showtimes.
  async function openMovie(movie) {
    try {
      setLoading(true)
      setError('')
      setMessage('')

      setSelectedMovie(movie)
      setSelectedShowtime(null)
      setSelectedSeats([])
      setSeats([])
      setShowtimes([])
      setSelectedDate('')
      setSelectedTheaterId('')
      setPendingBooking(null)
      setBooking(null)

      const [showtimeResponse, theaterResponse] = await Promise.all([
        axios.get(`${API}/showtimes/movie/${movie.id}`),
        axios.get(`${API}/theaters`)
      ])

      const movieShowtimes = Array.isArray(showtimeResponse.data)
        ? showtimeResponse.data
        : []

      const theaterList = Array.isArray(theaterResponse.data)
        ? theaterResponse.data
        : []

      console.log('Movie showtimes:', movieShowtimes)
      console.log('Available theaters:', theaterList)

      setShowtimes(movieShowtimes)
      setTheaters(theaterList)

      if (theaterList.length === 0) {
        setError('No theaters are available currently.')
        return
      }

      if (movieShowtimes.length === 0) {
        setError('No showtimes are available for this movie.')
        return
      }

      // Keep only showtimes whose theater is assigned and exists.
      const assignedShowtimes = movieShowtimes.filter(show =>
        show.theaterId !== null &&
        show.theaterId !== undefined &&
        theaterList.some(
          theater => String(theater.id) === String(show.theaterId)
        )
      )

      if (assignedShowtimes.length === 0) {
        setError(
          'No assigned theaters found for this movie. Please check the showtime assignments.'
        )
        return
      }

      // Select the first theater that has assigned showtimes.
      const firstShowtime = assignedShowtimes[0]
      const firstTheaterId = String(firstShowtime.theaterId)

      setSelectedTheaterId(firstTheaterId)

      // Find dates available at the selected theater.
      const dates = [
        ...new Set(
          assignedShowtimes
            .filter(
              show => String(show.theaterId) === firstTheaterId
            )
            .map(show => getDateKey(show.startTime))
            .filter(Boolean)
        )
      ].sort()

      setSelectedDate(dates[0] || '')

      setPage('schedule')
    } catch (err) {
      console.error('Movie/showtime loading error:', err)

      setError(
        err.response?.data?.message ||
        'Unable to load movie showtimes. Please try again.'
      )
    } finally {
      setLoading(false)
    }
  }

  // Change selected theater.
  function selectTheater(theaterId) {
    setSelectedTheaterId(String(theaterId))
    setSelectedShowtime(null)
    setSelectedSeats([])
    setSeats([])
    setPendingBooking(null)
    setBooking(null)
    setError('')
    setMessage('')

    const dates = [
      ...new Set(
        showtimes
          .filter(show => String(show.theaterId) === String(theaterId))
          .map(show => getDateKey(show.startTime))
          .filter(Boolean)
      )
    ].sort()

    setSelectedDate(dates[0] || '')
  }

  // Select a showtime and load available seats.
  async function selectShowtime(showtime) {
    try {
      setLoading(true)
      setError('')
      setMessage('')

      const response = await axios.get(
        `${API}/showtimes/${showtime.id}/seats`
      )

      setSelectedShowtime(showtime)
      setSeats(Array.isArray(response.data) ? response.data : [])
      setSelectedSeats([])
      setPendingBooking(null)
      setBooking(null)
      setPage('seats')
    } catch (err) {
      console.error('Seat loading error:', err)
      setError('Unable to load seats for this showtime.')
    } finally {
      setLoading(false)
    }
  }

  // Select or deselect seats.
  function toggleSeat(seat) {
    if (seat.status !== 'AVAILABLE') return

    setSelectedSeats(current => {
      if (current.includes(seat.seatNumber)) {
        return current.filter(item => item !== seat.seatNumber)
      }

      if (current.length >= 6) {
        setError('You can select a maximum of 6 seats.')
        return current
      }

      setError('')

      return [...current, seat.seatNumber]
    })
  }

  // Validate customer information before payment.
  function proceedToPayment() {
    if (!name.trim() || !email.trim() || !phoneNumber.trim()) {
      setError('Please enter your name, email and phone number.')
      return
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      setError('Please enter a valid email address.')
      return
    }

    if (!/^\+?[0-9]{10,13}$/.test(phoneNumber.trim())) {
      setError('Enter a valid phone number with 10 to 13 digits.')
      return
    }

    if (!selectedSeats.length) {
      setError('Please select at least one seat.')
      return
    }

    if (!selectedShowtime) {
      setError('Please select a showtime.')
      return
    }

    setError('')
    setMessage('')
    setPage('payment')
  }

  // Create booking and process demo payment.
  async function completeDemoPayment() {
    if (loading) return

    try {
      setLoading(true)
      setError('')
      setMessage('')

      let pending = pendingBooking

      if (!pending) {
        const response = await axios.post(`${API}/bookings`, {
          name: name.trim(),
          email: email.trim(),
          phoneNumber: phoneNumber.trim(),
          movieId: selectedMovie.id,
          showtimeId: selectedShowtime.id,
          seatNumbers: [...selectedSeats],
          paymentMethod,
          idempotencyKey: crypto.randomUUID()
        })

        pending = response.data
        setPendingBooking(pending)
      }

      const paymentResponse = await axios.post(
        `${API}/bookings/${pending.id}/demo-payment`,
        { success: true }
      )

      const confirmedBooking = paymentResponse.data

      if (
        confirmedBooking.status !== 'CONFIRMED' ||
        confirmedBooking.paymentStatus !== 'SUCCESS'
      ) {
        throw new Error(
          'Payment was not confirmed. Please try again.'
        )
      }

      // Refresh complete booking details from the backend.
      const bookingResponse = await axios.get(
        `${API}/bookings/${confirmedBooking.id}`
      )

      const completeBooking = bookingResponse.data

      setBooking(completeBooking)
      setPendingBooking(null)
      setSelectedSeats([])

      const seatResponse = await axios.get(
        `${API}/showtimes/${selectedShowtime.id}/seats`
      )

      setSeats(Array.isArray(seatResponse.data) ? seatResponse.data : [])

      setMessage(
        `Booking confirmed! Booking ID: ${completeBooking.id}`
      )

      setPage('confirmation')
    } catch (err) {
      console.error('Booking/payment error:', err)

      setError(
        err.response?.data?.message ||
        err.message ||
        'Demo payment failed. Please try again.'
      )
    } finally {
      setLoading(false)
    }
  }

  // Load booking history using customer email.
  async function loadHistory() {
    if (!email.trim()) {
      setError('Enter your email address to view bookings.')
      return
    }

    try {
      setLoading(true)
      setError('')

      const response = await axios.get(`${API}/users/bookings`, {
        params: { email: email.trim() }
      })

      setHistory(Array.isArray(response.data) ? response.data : [])
      setHistoryLoaded(true)
    } catch (err) {
      console.error('Booking history error:', err)
      setError('Unable to load booking history.')
    } finally {
      setLoading(false)
    }
  }

  // Open a booking and fetch complete details.
  async function loadBookingDetails(id) {
    try {
      setLoading(true)
      setError('')
      setMessage('')

      const response = await axios.get(`${API}/bookings/${id}`)

      setBooking(response.data)
      setPage('booking-details')
    } catch (err) {
      console.error('Booking details error:', err)

      setError(
        err.response?.data?.message ||
        'Unable to load this booking. Please try again.'
      )
    } finally {
      setLoading(false)
    }
  }

  // Cancel an existing booking.
  async function cancelBooking(id) {
    try {
      setLoading(true)
      setError('')

      await axios.put(`${API}/bookings/${id}/cancel`, { email })

      setMessage('Booking cancelled successfully.')

      const response = await axios.get(`${API}/users/bookings`, {
        params: { email: email.trim() }
      })

      setHistory(Array.isArray(response.data) ? response.data : [])
      setHistoryLoaded(true)
    } catch (err) {
      console.error('Booking cancellation error:', err)

      setError(
        err.response?.data?.message ||
        'Unable to cancel this booking.'
      )
    } finally {
      setLoading(false)
    }
  }

  function navigate(target) {
    setPage(target)
    setError('')
    setMessage('')
  }

  function goHome() {
    setPage('dashboard')
    setSelectedMovie(null)
    setSelectedTheaterId('')
    setSelectedShowtime(null)
    setSelectedSeats([])
    setPendingBooking(null)
    setBooking(null)
    setError('')
    setMessage('')
  }

  // Handle both absolute and relative movie image URLs.
  function poster(movie) {
    if (movie.imageUrl) {
      return movie.imageUrl.startsWith('http')
        ? movie.imageUrl
        : `${BACKEND_URL}${movie.imageUrl.startsWith('/') ? '' : '/'}${movie.imageUrl}`
    }

    const index = movies.findIndex(item => item.id === movie.id)

    return posterImages[
      Math.max(index, 0) % posterImages.length
    ]
  }

  const availableSeats = seats.filter(
    seat => seat.status === 'AVAILABLE'
  ).length

  const selectedTheater = theaters.find(
    theater => String(theater.id) === String(selectedTheaterId)
  )

  const availableDates = [
    ...new Set(
      showtimes
        .filter(show => String(show.theaterId) === String(selectedTheaterId))
        .map(show => getDateKey(show.startTime))
        .filter(Boolean)
    )
  ].sort()

  const dateShowtimes = showtimes.filter(
    show =>
      String(show.theaterId) === String(selectedTheaterId) &&
      getDateKey(show.startTime) === selectedDate
  )

  return (
    <div className="cinema-app">
      <aside className="cinema-sidebar">
        <button className="cinema-logo" onClick={goHome}>
          <i className="bi bi-film"></i>
          <span>CineReserve</span>
        </button>

        <div className="sidebar-heading">MENU</div>

        <button
          className={`side-link ${page === 'dashboard' ? 'active' : ''}`}
          onClick={() => navigate('dashboard')}
        >
          <i className="bi bi-grid"></i> Dashboard
        </button>

        <button
          className={`side-link ${page === 'movies' ? 'active' : ''}`}
          onClick={() => navigate('movies')}
        >
          <i className="bi bi-camera-reels"></i> Movies
        </button>

        <button
          className={`side-link ${
            page === 'showtimes' || page === 'schedule' ? 'active' : ''
          }`}
          onClick={() => navigate('showtimes')}
        >
          <i className="bi bi-clock-history"></i> Showtimes
        </button>

        <button
          className={`side-link ${
            page === 'bookings' || page === 'booking-details' ? 'active' : ''
          }`}
          onClick={() => navigate('bookings')}
        >
          <i className="bi bi-ticket-perforated"></i> Bookings
        </button>

        <div className="sidebar-bottom">
          <div className="sidebar-promo">
            <i className="bi bi-stars"></i>
            <h6>Enjoy the show!</h6>
            <p>Book your favourite movie seats today.</p>
            <button onClick={() => navigate('movies')}>
              Explore Movies
            </button>
          </div>

          <p className="sidebar-footer">Movie Seat Reservation</p>
        </div>
      </aside>

      <main className="cinema-main">
        <header className="cinema-topbar">
          <div>
            <h5>Cinema Dashboard</h5>
            <small>Discover movies and book your seats</small>
          </div>

          <div className="topbar-actions">
            <button onClick={loadMovies} title="Refresh movies">
              <i className="bi bi-arrow-clockwise"></i>
            </button>

            <button onClick={() => navigate('bookings')}>
              <i className="bi bi-ticket-perforated"></i> My Bookings
            </button>
          </div>
        </header>

        <div className="cinema-content">
          {error && (
            <div className="alert alert-danger">
              {error}

              <button
                className="btn-close float-end"
                onClick={() => setError('')}
              ></button>
            </div>
          )}

          {message && page !== 'confirmation' && (
            <div className="alert alert-success">
              {message}
            </div>
          )}

          {loading && (
            <div className="loading-area">
              <div className="spinner-border text-warning"></div>
              <p>Loading...</p>
            </div>
          )}

          {page === 'dashboard' && (
            <>
              <section className="welcome-banner">
                <div>
                  <span className="eyebrow">
                    WELCOME TO CINERESERVE
                  </span>

                  <h1>
                    Your next movie<br />
                    experience starts here.
                  </h1>

                  <p>
                    Discover amazing movies and reserve your favourite seats.
                  </p>

                  <button onClick={() => navigate('movies')}>
                    Explore Movies <i className="bi bi-arrow-right"></i>
                  </button>
                </div>

                <div className="banner-decoration">
                  <i className="bi bi-camera-reels-fill"></i>
                </div>
              </section>

              <section className="stats-grid">
                <div className="stat-card">
                  <div className="stat-icon purple">
                    <i className="bi bi-film"></i>
                  </div>

                  <div>
                    <small>Total Movies</small>
                    <h3>{movies.length}</h3>
                  </div>
                </div>

                <div className="stat-card">
                  <div className="stat-icon orange">
                    <i className="bi bi-ticket-perforated"></i>
                  </div>

                  <div>
                    <small>My Bookings</small>
                    <h3>{history.length}</h3>
                  </div>
                </div>

                <div className="stat-card">
                  <div className="stat-icon green">
                    <i className="bi bi-calendar-event"></i>
                  </div>

                  <div>
                    <small>Available Shows</small>
                    <h3>{showtimes.length}</h3>
                  </div>
                </div>
              </section>

              <section className="section-heading">
                <div>
                  <span className="eyebrow">EXPLORE CINEMA</span>
                  <h2>Now Showing</h2>
                </div>

                <button onClick={() => navigate('movies')}>
                  View All <i className="bi bi-arrow-right"></i>
                </button>
              </section>

              <div className="movie-grid">
                {movies.slice(0, 4).map(movie => (
                  <MovieCard
                    key={movie.id}
                    movie={movie}
                    image={poster(movie)}
                    onSelect={() => openMovie(movie)}
                  />
                ))}
              </div>

              {movies.length === 0 && !loading && (
                <p className="empty-state">
                  No movies available currently.
                </p>
              )}
            </>
          )}

          {page === 'movies' && (
            <>
              <section className="page-heading">
                <span className="eyebrow">
                  FIND YOUR NEXT FAVOURITE
                </span>

                <h1>All Movies</h1>

                <p>
                  Choose a movie and select your preferred theater and showtime.
                </p>
              </section>

              <div className="movie-grid">
                {movies.map(movie => (
                  <MovieCard
                    key={movie.id}
                    movie={movie}
                    image={poster(movie)}
                    onSelect={() => openMovie(movie)}
                  />
                ))}
              </div>
            </>
          )}

          {page === 'showtimes' && (
            <>
              <section className="page-heading">
                <span className="eyebrow">PLAN YOUR MOVIE</span>
                <h1>Movie Showtimes</h1>

                <p>
                  Select a movie to see available theaters, dates and timings.
                </p>
              </section>

              <div className="showtime-list">
                {movies.map(movie => (
                  <div className="showtime-card" key={movie.id}>
                    <img src={poster(movie)} alt={movie.title} />

                    <div className="showtime-info">
                      <h4>{movie.title}</h4>

                      <p>
                        {movie.genre || 'Movie'} · {movie.language || 'Language not specified'}
                      </p>

                      <div className="showtime-meta">
                        <span>
                          <i className="bi bi-hourglass"></i>{' '}
                          {movie.durationMinutes || '-'} min
                        </span>
                      </div>
                    </div>

                    <div className="showtime-book">
                      <strong>₹{movie.price || 150}</strong>
                      <small>Per ticket</small>

                      <button onClick={() => openMovie(movie)}>
                        Select Show
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </>
          )}

          {page === 'schedule' && selectedMovie && (
            <>
              <button
                className="back-button"
                onClick={() => navigate('movies')}
              >
                <i className="bi bi-arrow-left"></i> Back to Movies
              </button>

              <section className="page-heading">
                <span className="eyebrow">CHOOSE YOUR SHOW</span>
                <h1>{selectedMovie.title}</h1>
                <p>Select your preferred theater, date and showtime.</p>
              </section>

              <section className="booking-form-panel">
                <h3>
                  <i className="bi bi-building"></i> Select Theater
                </h3>

                <p>Choose the cinema where you want to watch this movie.</p>

                <div className="theater-selection-grid">
                  {theaters.map(theater => {
                    const hasShows = showtimes.some(
                      show => String(show.theaterId) === String(theater.id)
                    )

                    return (
                      <button
                        type="button"
                        key={theater.id}
                        disabled={!hasShows}
                        className={`theater-option ${
                          String(selectedTheaterId) === String(theater.id)
                            ? 'active'
                            : ''
                        }`}
                        onClick={() => selectTheater(theater.id)}
                      >
                        <i className="bi bi-building"></i>

                        <strong>{theater.name}</strong>

                        <span>{theater.location}</span>

                        <small>{theater.address}</small>

                        {!hasShows && (
                          <small>No shows available</small>
                        )}

                        {hasShows && (
                          <small>
                            <i className="bi bi-check-circle"></i> Shows available
                          </small>
                        )}
                      </button>
                    )
                  })}
                </div>

                {selectedTheater && (
                  <div className="alert alert-info mt-3">
                    <strong>Selected Theater:</strong>{' '}
                    {selectedTheater.name} — {selectedTheater.location}
                  </div>
                )}

                <div className="divider"></div>

                <h3>
                  <i className="bi bi-calendar-event"></i> Select Date
                </h3>

                <div className="date-selection-grid">
                  {availableDates.map(date => (
                    <button
                      key={date}
                      className={`date-option ${
                        selectedDate === date ? 'active' : ''
                      }`}
                      onClick={() => {
                        setSelectedDate(date)
                        setSelectedShowtime(null)
                      }}
                    >
                      <i className="bi bi-calendar3"></i>
                      <span>
                        {formatDate(date + 'T12:00:00')}
                      </span>
                    </button>
                  ))}
                </div>

                <div className="divider"></div>

                <h3>
                  <i className="bi bi-clock"></i> Select Showtime
                </h3>

                <p>
                  {selectedTheater
                    ? `Available timings at ${selectedTheater.name}.`
                    : 'Choose a theater first.'}
                </p>

                <div className="showtime-options">
                  {dateShowtimes.map(showtime => (
                    <button
                      key={showtime.id}
                      className="showtime-option"
                      onClick={() => selectShowtime(showtime)}
                    >
                      <i className="bi bi-play-circle"></i>

                      <strong>
                        {formatTime(showtime.startTime)}
                      </strong>

                      <small>₹{showtime.price} per ticket</small>
                    </button>
                  ))}
                </div>

                {selectedTheaterId && dateShowtimes.length === 0 && (
                  <p className="empty-state">
                    No showtimes available at this theater for the selected date.
                    Please select another date or theater.
                  </p>
                )}
              </section>
            </>
          )}

          {page === 'seats' && selectedMovie && selectedShowtime && (
            <>
              <button
                className="back-button"
                onClick={() => navigate('schedule')}
              >
                <i className="bi bi-arrow-left"></i> Back to Showtimes
              </button>

              <section className="selected-movie-banner">
                <img
                  src={poster(selectedMovie)}
                  alt={selectedMovie.title}
                />

                <div>
                  <span className="eyebrow">YOUR SELECTED SHOW</span>

                  <h2>{selectedMovie.title}</h2>

                  <p>
                    {selectedMovie.genre} · {selectedMovie.language}
                  </p>

                  <p>
                    <i className="bi bi-building"></i>{' '}
                    {selectedShowtime.theaterName || 'Theater not available'}
                  </p>

                  <p>
                    <i className="bi bi-geo-alt"></i>{' '}
                    {selectedShowtime.theaterLocation || ''}
                  </p>

                  <p>
                    <i className="bi bi-hourglass"></i>{' '}
                    {selectedMovie.durationMinutes} minutes
                  </p>

                  <p>
                    <i className="bi bi-calendar"></i>{' '}
                    {formatDate(selectedShowtime.startTime)}
                  </p>

                  <p>
                    <i className="bi bi-stopwatch"></i>{' '}
                    {formatTime(selectedShowtime.startTime)}
                  </p>

                  <p>
                    <i className="bi bi-currency-rupee"></i>{' '}
                    {selectedShowtime.price} per ticket
                  </p>
                </div>
              </section>

              <section className="seat-panel">
                <h3>Select Your Seats</h3>

                <div className="screen-shape">
                  SCREEN THIS WAY
                </div>

                <div className="seat-legend">
                  <span>
                    <i className="bi bi-square-fill text-success"></i>{' '}
                    Available ({availableSeats})
                  </span>

                  <span>
                    <i className="bi bi-square-fill text-primary"></i>{' '}
                    Selected
                  </span>

                  <span>
                    <i className="bi bi-square-fill text-danger"></i>{' '}
                    Booked
                  </span>
                </div>

                <div className="seat-grid">
                  {seats.map(seat => {
                    const selected = selectedSeats.includes(
                      seat.seatNumber
                    )

                    const booked = seat.status !== 'AVAILABLE'

                    return (
                      <button
                        key={seat.id}
                        disabled={booked}
                        onClick={() => toggleSeat(seat)}
                        className={`seat-button ${
                          booked
                            ? 'booked'
                            : selected
                              ? 'selected'
                              : 'available'
                        }`}
                      >
                        {seat.seatNumber}
                      </button>
                    )
                  })}
                </div>
              </section>

              <section className="booking-form-panel">
                <h3>Customer Details</h3>

                <div className="row g-3">
                  <div className="col-md-6">
                    <label className="form-label">Full Name</label>

                    <input
                      className="form-control"
                      value={name}
                      onChange={e => setName(e.target.value)}
                      placeholder="Enter your full name"
                    />
                  </div>

                  <div className="col-md-6">
                    <label className="form-label">Email Address</label>

                    <input
                      type="email"
                      className="form-control"
                      value={email}
                      onChange={e => setEmail(e.target.value)}
                      placeholder="Enter your email"
                    />
                  </div>

                  <div className="col-md-6">
                    <label className="form-label">Phone Number</label>

                    <input
                      type="tel"
                      className="form-control"
                      value={phoneNumber}
                      onChange={e => setPhoneNumber(e.target.value)}
                      placeholder="10-digit phone number"
                      maxLength={13}
                    />
                  </div>
                </div>

                <div className="price-summary">
                  <h4>Booking Summary</h4>

                  <p>Movie: {selectedMovie.title}</p>

                  <p>
                    Theater: {selectedShowtime.theaterName || '-'}
                  </p>

                  <p>
                    Location: {selectedShowtime.theaterLocation || '-'}
                  </p>

                  <p>
                    Theater Address: {selectedShowtime.theaterAddress || '-'}
                  </p>

                  <p>
                    Date: {formatDate(selectedShowtime.startTime)}
                  </p>

                  <p>
                    Time: {formatTime(selectedShowtime.startTime)}
                  </p>

                  <p>
                    Selected seats: {selectedSeats.join(', ') || 'None'}
                  </p>

                  <p>Number of seats: {selectedSeats.length}</p>
                  <p>Ticket price: ₹{price.toFixed(2)}</p>
                  <p>Subtotal: ₹{subtotal.toFixed(2)}</p>
                  <p>Discount: ₹{discount.toFixed(2)}</p>

                  <h3>Total Amount: ₹{total.toFixed(2)}</h3>

                  <button
                    className="primary-book-button"
                    onClick={proceedToPayment}
                    disabled={loading || selectedSeats.length === 0}
                  >
                    Continue to Payment{' '}
                    <i className="bi bi-arrow-right"></i>
                  </button>
                </div>
              </section>
            </>
          )}

          {page === 'payment' && (
            <section className="booking-form-panel payment-panel">
              <button
                className="back-button"
                onClick={() => setPage('seats')}
              >
                <i className="bi bi-arrow-left"></i> Back to Booking
              </button>

              <span className="eyebrow">SECURE DEMO CHECKOUT</span>

              <h1>Payment</h1>

              <p>
                This is a demonstration only. No real money will be charged.
              </p>

              <div className="price-summary">
                <h4>Order Summary</h4>

                <p>Customer: {name}</p>
                <p>Movie: {selectedMovie?.title}</p>

                <p>
                  Theater: {selectedShowtime?.theaterName || '-'}
                </p>

                <p>
                  Location: {selectedShowtime?.theaterLocation || '-'}
                </p>

                <p>
                  Theater Address: {selectedShowtime?.theaterAddress || '-'}
                </p>

                <p>
                  Show: {formatDate(selectedShowtime?.startTime)} ·{' '}
                  {formatTime(selectedShowtime?.startTime)}
                </p>

                <p>Seats: {selectedSeats.join(', ')}</p>
                <p>Subtotal: ₹{subtotal.toFixed(2)}</p>
                <p>Offer discount: ₹{discount.toFixed(2)}</p>

                <h2>Amount to Pay: ₹{total.toFixed(2)}</h2>
              </div>

              <h4 className="mt-4">
                Choose Demo Payment Method
              </h4>

              <div className="row g-3">
                {[
                  {
                    value: 'UPI Demo',
                    icon: 'bi-phone',
                    label: 'UPI Demo'
                  },
                  {
                    value: 'Card Demo',
                    icon: 'bi-credit-card',
                    label: 'Card Demo'
                  },
                  {
                    value: 'Net Banking Demo',
                    icon: 'bi-bank',
                    label: 'Net Banking Demo'
                  }
                ].map(method => (
                  <div className="col-md-4" key={method.value}>
                    <button
                      type="button"
                      className={`payment-method-option ${
                        paymentMethod === method.value ? 'active' : ''
                      }`}
                      onClick={() => setPaymentMethod(method.value)}
                    >
                      <i className={`bi ${method.icon}`}></i>
                      <strong>{method.label}</strong>
                    </button>
                  </div>
                ))}
              </div>

              <div className="alert alert-info mt-4">
                <i className="bi bi-info-circle"></i>{' '}
                Demo mode: no card number, bank password, UPI PIN or real
                payment details are required.
              </div>

              <button
                className="primary-book-button w-100"
                disabled={loading}
                onClick={completeDemoPayment}
              >
                {loading
                  ? 'Processing Demo Payment...'
                  : `Simulate Successful Payment · ₹${total.toFixed(2)}`}
              </button>
            </section>
          )}

          {(page === 'confirmation' || page === 'booking-details') &&
            booking && (
              <TicketDetails
                booking={booking}
                qrCode={qrCode}
                onBack={() => {
                  if (page === 'booking-details') {
                    setPage('bookings')
                  } else {
                    goHome()
                  }
                }}
                onHistory={() => navigate('bookings')}
                isHistory={page === 'booking-details'}
              />
            )}

          {page === 'bookings' && (
            <>
              <section className="page-heading">
                <span className="eyebrow">YOUR TICKETS</span>
                <h1>My Bookings</h1>

                <p>
                  Click any booking to view its complete ticket and QR code.
                </p>
              </section>

              <div className="search-bookings">
                <label className="form-label">Email Address</label>

                <div className="input-group">
                  <input
                    type="email"
                    className="form-control"
                    value={email}
                    onChange={e => {
                      setEmail(e.target.value)
                      setHistoryLoaded(false)
                    }}
                    placeholder="Enter your booking email"
                  />

                  <button
                    className="btn btn-warning"
                    onClick={loadHistory}
                  >
                    Search Bookings
                  </button>
                </div>
              </div>

              {historyLoaded && history.length === 0 && (
                <p className="empty-state">
                  No bookings found for this email.
                </p>
              )}

              {history.map(item => (
                <div
                  className="booking-card clickable-booking"
                  key={item.id}
                  role="button"
                  tabIndex={0}
                  onClick={() => loadBookingDetails(item.id)}
                  onKeyDown={e => {
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.preventDefault()
                      loadBookingDetails(item.id)
                    }
                  }}
                >
                  <div className="booking-ticket-icon">
                    <i className="bi bi-ticket-perforated"></i>
                  </div>

                  <div className="booking-info">
                    <span className="eyebrow">
                      BOOKING #{item.id}
                    </span>

                    <h4>
                      {item.movieTitle || 'Movie Reservation'}
                    </h4>

                    <p>Customer: {item.customerName || '-'}</p>

                    <p>
                      <i className="bi bi-building"></i>{' '}
                      Theater: {item.theaterName || 'Not available'}
                    </p>

                    <p>
                      <i className="bi bi-geo-alt"></i>{' '}
                      Location: {item.theaterLocation || 'Not available'}
                    </p>

                    <p>
                      <i className="bi bi-geo-alt-fill"></i>{' '}
                      Theater Address: {item.theaterAddress || 'Not available'}
                    </p>

                    <p>
                      Show Date:{' '}
                      {item.showtimeStartTime
                        ? formatDate(item.showtimeStartTime)
                        : 'Not available'}
                    </p>

                    <p>
                      Show Time:{' '}
                      {item.showtimeStartTime
                        ? formatTime(item.showtimeStartTime)
                        : 'Not available'}
                    </p>

                    <p>
                      Seats: {item.seatNumbers?.join(', ') || '-'}
                    </p>

                    <p>
                      Payment: {item.paymentMethod || '-'} ·{' '}
                      {item.paymentStatus || '-'}
                    </p>

                    <strong>
                      ₹{Number(item.totalAmount || 0).toFixed(2)}
                    </strong>

                    <p className="click-booking-hint">
                      <i className="bi bi-eye"></i>{' '}
                      Click to view full ticket and QR code
                    </p>
                  </div>

                  <div className="booking-actions">
                    <span
                      className={`status-pill ${
                        item.status === 'CONFIRMED'
                          ? 'confirmed'
                          : 'cancelled'
                      }`}
                    >
                      {item.status}
                    </span>

                    {item.status === 'CONFIRMED' && (
                      <button
                        className="cancel-button"
                        disabled={loading}
                        onClick={e => {
                          e.stopPropagation()
                          cancelBooking(item.id)
                        }}
                      >
                        Cancel Booking
                      </button>
                    )}

                    <button
                      className="view-ticket-button"
                      disabled={loading}
                      onClick={e => {
                        e.stopPropagation()
                        loadBookingDetails(item.id)
                      }}
                    >
                      View Ticket <i className="bi bi-arrow-right"></i>
                    </button>
                  </div>
                </div>
              ))}
            </>
          )}
        </div>

        <footer className="cinema-footer">
          <span>© 2026 CineReserve</span>
          <span>Movie Seat Reservation System</span>
        </footer>
      </main>
    </div>
  )
}

function TicketDetails({
  booking,
  qrCode,
  onBack,
  onHistory,
  isHistory
}) {
  return (
    <section className="confirmation-panel ticket-confirmation">
      <div className="success-icon">
        <i
          className={`bi ${
            booking.status === 'CONFIRMED'
              ? 'bi-check-lg'
              : 'bi-ticket-perforated'
          }`}
        ></i>
      </div>

      <span className="eyebrow">CINERESERVE E-TICKET</span>

      <h1>
        {isHistory ? 'Booking Details' : 'Booking Successful!'}
      </h1>

      <p>
        {booking.status === 'CONFIRMED'
          ? 'Your booking details and payment information are shown below.'
          : `Booking status: ${booking.status}`}
      </p>

      <div className="ticket-card">
        <div className="ticket-header">
          <div>
            <h2>
              <i className="bi bi-film"></i> CineReserve
            </h2>

            <small>Movie Admission Ticket</small>
          </div>

          <span
            className={`status-pill ${
              booking.status === 'CONFIRMED'
                ? 'confirmed'
                : 'cancelled'
            }`}
          >
            {booking.status}
          </span>
        </div>

        <div className="ticket-booking-id">
          <small>BOOKING ID</small>
          <h3>#{booking.id}</h3>
        </div>

        <div className="ticket-details-grid">
          <div>
            <small>CUSTOMER NAME : </small>
            <strong>{booking.customerName || '-'}</strong>
          </div>

          <div>
            <small>EMAIL : </small>
            <strong>{booking.email || '-'}</strong>
          </div>

          <div>
            <small>PHONE NUMBER : </small>
            <strong>{booking.phoneNumber || '-'}</strong>
          </div>

          <div>
            <small>MOVIE : </small>
            <strong>{booking.movieTitle || '-'}</strong>
          </div>

          <div>
            <small>THEATER NAME : </small>
            <strong>{booking.theaterName || 'Not available'}</strong>
          </div>

          <div>
            <small>THEATER LOCATION : </small>
            <strong>{booking.theaterLocation || 'Not available'}</strong>
          </div>

          <div>
            <small>THEATER ADDRESS : </small>
            <strong>{booking.theaterAddress || 'Not available'}</strong>
          </div>

          <div>
            <small>SHOW DATE : </small>
            <strong>{formatDate(booking.showtimeStartTime)}</strong>
          </div>

          <div>
            <small>SHOW TIME : </small>
            <strong>{formatTime(booking.showtimeStartTime)}</strong>
          </div>

          <div>
            <small>SEATS : </small>
            <strong>{booking.seatNumbers?.join(', ') || '-'}</strong>
          </div>

          <div>
            <small>NUMBER OF TICKETS : </small>
            <strong>{booking.totalSeats ?? '-'}</strong>
          </div>
        </div>

        <div className="ticket-divider"></div>

        <div className="ticket-price-row">
          <span>Ticket price : </span>

          <strong>
            ₹{Number(booking.ticketPrice || 0).toFixed(2)} ×{' '}
            {booking.totalSeats || 0}
          </strong>
        </div>

        <div className="ticket-price-row">
          <span>Subtotal : </span>
          <strong>
            ₹{Number(booking.subtotal || 0).toFixed(2)}
          </strong>
        </div>

        <div className="ticket-price-row discount-row">
          <span>Offer discount : </span>

          <strong>
            - ₹{Number(booking.discountAmount || 0).toFixed(2)}
          </strong>
        </div>

        <div className="ticket-total">
          <span>TOTAL AMOUNT : </span>

          <strong>
            ₹{Number(booking.totalAmount || 0).toFixed(2)}
          </strong>
        </div>

        <div className="ticket-payment">
          <div>
            <small>PAYMENT METHOD : </small>
            <strong>{booking.paymentMethod || '-'}</strong>
          </div>

          <div>
            <small>PAYMENT STATUS : </small>
            <strong>{booking.paymentStatus || '-'}</strong>
          </div>

          <div>
            <small>TRANSACTION ID : </small>
            <strong>
              {booking.paymentReference || '-'}
            </strong>
          </div>
        </div>

        <div className="ticket-qr">
          {qrCode ? (
            <img
              src={qrCode}
              alt={`QR code for booking ${booking.id}`}
            />
          ) : (
            <p>Generating QR code...</p>
          )}

          <strong>Scan to view booking information</strong>

          <small>Booking ID : #{booking.id}</small>

          <small>
            Keep this ticket for your movie entry.
          </small>
        </div>

        <div className="ticket-footer">
          Thank you for booking with CineReserve!
        </div>
      </div>

      <div className="ticket-action-buttons">
        <button onClick={onBack}>
          <i className="bi bi-arrow-left"></i>{' '}
          {isHistory
            ? 'Back to Bookings'
            : 'Back to Dashboard'}
        </button>

        <button
          className="secondary-confirm-button"
          onClick={onHistory}
        >
          View My Bookings
        </button>
      </div>
    </section>
  )
}

function MovieCard({ movie, image, onSelect }) {
  return (
    <article className="movie-card">
      <div className="movie-poster">
        <img src={image} alt={movie.title} />

        <span className="poster-tag">
          {movie.genre || 'MOVIE'}
        </span>
      </div>

      <div className="movie-card-body">
        <h3>{movie.title}</h3>

        <p className="movie-description">
          {movie.description ||
            'Discover this movie in our cinema.'}
        </p>

        <div className="movie-details">
          <span>
            <i className="bi bi-clock"></i>{' '}
            {movie.durationMinutes || '-'} min
          </span>

          <span>
            <i className="bi bi-translate"></i>{' '}
            {movie.language || 'English'}
          </span>
        </div>

        <div className="movie-card-bottom">
          <div>
            <strong>₹{movie.price || 150}</strong>
            <small> / ticket</small>
          </div>

          <button onClick={onSelect}>
            Book Now <i className="bi bi-arrow-right"></i>
          </button>
        </div>

        <div className="movie-show-date">
          <i className="bi bi-calendar-event"></i>{' '}
          Select your preferred date and time
        </div>
      </div>
    </article>
  )
}

export default App
