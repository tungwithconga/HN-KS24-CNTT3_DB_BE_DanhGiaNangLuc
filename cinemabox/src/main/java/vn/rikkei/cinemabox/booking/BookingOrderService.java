package vn.rikkei.cinemabox.booking;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.cinemabox.common.ApiException;
import vn.rikkei.cinemabox.common.ResourceNotFoundException;
import vn.rikkei.cinemabox.customer.Customer;
import vn.rikkei.cinemabox.customer.CustomerRepository;
import vn.rikkei.cinemabox.payment.PaymentGateway;
import vn.rikkei.cinemabox.showtime.Showtime;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

/**
 * Đặt vé và huỷ vé (tầng Junior).
 *
 * <p>Chống bán vượt ghế: trừ ghế bằng một câu UPDATE có điều kiện
 * ({@code available_seats >= quantity}) ngay đầu transaction. Câu UPDATE giữ khoá dòng suất chiếu
 * đến khi commit/rollback, nên các request cùng suất chiếu xếp hàng lần lượt và luôn thấy số ghế mới nhất.
 *
 * <p>Hoàn tác khi thanh toán lỗi: việc trừ ghế, gọi cổng thanh toán và lưu vé nằm trong cùng một
 * transaction. {@code PaymentFailedException} là RuntimeException nên Spring rollback toàn bộ:
 * số ghế trở về như cũ và không có vé nào được lưu.
 */
@Service
public class BookingOrderService {

    static final String CONFIRMED = "CONFIRMED";
    static final String CANCELLED = "CANCELLED";
    static final String GOLD = "GOLD";
    /** Khách GOLD trả 85% (giảm 15%). */
    static final long GOLD_PERCENT = 85;

    private static final Logger log = LoggerFactory.getLogger(BookingOrderService.class);

    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final ShowtimeRepository showtimeRepository;
    private final PaymentGateway paymentGateway;

    public BookingOrderService(BookingRepository bookingRepository,
                               CustomerRepository customerRepository,
                               ShowtimeRepository showtimeRepository,
                               PaymentGateway paymentGateway) {
        this.bookingRepository = bookingRepository;
        this.customerRepository = customerRepository;
        this.showtimeRepository = showtimeRepository;
        this.paymentGateway = paymentGateway;
    }

    @Transactional
    public BookingResponse datVe(CreateBookingRequest req) {
        Customer customer = customerRepository.findById(req.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng id=" + req.customerId()));
        Showtime showtime = showtimeRepository.findById(req.showtimeId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy suất chiếu id=" + req.showtimeId()));
        int quantity = req.quantity();

        // 1. Giữ ghế: UPDATE có điều kiện, đồng thời khoá dòng suất chiếu tới cuối transaction.
        if (showtimeRepository.truGheNeuConDu(showtime.getId(), quantity) == 0) {
            throw new ApiException(HttpStatus.CONFLICT, "NOT_ENOUGH_SEATS",
                    "Suất chiếu id=" + showtime.getId() + " không còn đủ " + quantity + " ghế");
        }

        // 2. Thanh toán. Nếu bị từ chối, PaymentFailedException làm rollback cả việc trừ ghế ở bước 1.
        long totalAmount = tinhTongTien(showtime.getPrice(), quantity, customer.getMemberLevel());
        String paymentRef = paymentGateway.charge(customer.getId(), totalAmount);

        // 3. Lưu vé CONFIRMED kèm mã giao dịch.
        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setShowtime(showtime);
        booking.setQuantity(quantity);
        booking.setTotalAmount(totalAmount);
        booking.setStatus(CONFIRMED);
        booking.setPaymentRef(paymentRef);
        booking.setCreatedAt(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
        bookingRepository.save(booking);

        log.info("Đặt vé thành công id={} showtime={} quantity={} paymentRef={}",
                booking.getId(), showtime.getId(), quantity, paymentRef);
        return toResponse(booking, customer.getId(), showtime.getId(), CONFIRMED);
    }

    @Transactional
    public BookingResponse huyVe(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vé id=" + id));
        Long showtimeId = booking.getShowtime().getId();
        Long customerId = booking.getCustomer().getId();

        // Đổi trạng thái có điều kiện: hai request huỷ cùng lúc thì chỉ một request đổi được,
        // nên ghế không bao giờ bị trả lại hai lần.
        if (bookingRepository.doiTrangThai(id, CONFIRMED, CANCELLED) == 0) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_STATE",
                    "Vé id=" + id + " không ở trạng thái CONFIRMED nên không huỷ được");
        }
        showtimeRepository.congGhe(showtimeId, booking.getQuantity());

        return toResponse(booking, customerId, showtimeId, CANCELLED);
    }

    /** Giá vé × số vé; khách GOLD giảm 15%, làm tròn xuống tới đồng. */
    static long tinhTongTien(long price, int quantity, String memberLevel) {
        long gross = price * quantity;
        if (GOLD.equals(memberLevel)) {
            return Math.floorDiv(gross * GOLD_PERCENT, 100);
        }
        return gross;
    }

    private static BookingResponse toResponse(Booking b, Long customerId, Long showtimeId, String status) {
        return new BookingResponse(b.getId(), customerId, showtimeId, b.getQuantity(),
                b.getTotalAmount(), status, b.getPaymentRef(), b.getCreatedAt());
    }
}
