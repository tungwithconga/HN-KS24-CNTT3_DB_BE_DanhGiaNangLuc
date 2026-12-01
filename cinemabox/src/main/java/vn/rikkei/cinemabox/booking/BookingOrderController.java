package vn.rikkei.cinemabox.booking;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** API đặt vé / huỷ vé (tầng Junior). */
@RestController
@RequestMapping("/api/bookings")
public class BookingOrderController {

    private final BookingOrderService bookingOrderService;

    public BookingOrderController(BookingOrderService bookingOrderService) {
        this.bookingOrderService = bookingOrderService;
    }

    /** POST /api/bookings  body: { "customerId": 2, "showtimeId": 9, "quantity": 2 } */
    @PostMapping
    public ResponseEntity<BookingResponse> datVe(@Valid @RequestBody CreateBookingRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingOrderService.datVe(req));
    }

    /** POST /api/bookings/16/cancel */
    @PostMapping("/{id}/cancel")
    public BookingResponse huyVe(@PathVariable Long id) {
        return bookingOrderService.huyVe(id);
    }
}
