package vn.rikkei.cinemabox.booking;

public class BookingController {
    private BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    public BookingDetailResponse getBookingDetail(Long id) {
        return bookingService.getBookingDetail(id);
    }
}
