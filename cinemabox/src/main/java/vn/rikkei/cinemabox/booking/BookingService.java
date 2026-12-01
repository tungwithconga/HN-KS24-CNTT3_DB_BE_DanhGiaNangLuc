package vn.rikkei.cinemabox.booking;

import java.time.LocalDateTime;

public class BookingService {
    private BookingRepository bookingRepository;

    public BookingService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }
    public BookingDetailResponse getBookingDetail(Long id) {
        return bookingRepository.findById(id).map(booking -> {
            BookingDetailResponse response = new BookingDetailResponse();
            response.setId(booking.getId());
            response.setCustomerName(booking.getCustomer().getFullName());
            response.setCustomerEmail(booking.getCustomer().getEmail());
            response.setMovieTitle(booking.getShowtime().getMovie().getTitle());
            response.setShowtimeStartTime(booking.getShowtime().getStartTime());
            response.setStatus(booking.getStatus());
            return response;
        }).orElse(null);

    }
}

