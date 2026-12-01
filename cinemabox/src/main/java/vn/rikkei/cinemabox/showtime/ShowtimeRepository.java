package vn.rikkei.cinemabox.showtime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {

    /**
     * Trừ ghế nguyên tử: chỉ trừ khi còn đủ ghế.
     * Câu UPDATE khoá dòng của suất chiếu tới khi transaction kết thúc, nên các request khác
     * cùng suất chiếu phải chờ và được kiểm tra lại điều kiện trên số ghế mới nhất.
     *
     * @return 1 nếu đã trừ, 0 nếu không đủ ghế
     */
    @Modifying
    @Query("update Showtime s set s.availableSeats = s.availableSeats - :qty "
            + "where s.id = :id and s.availableSeats >= :qty")
    int truGheNeuConDu(@Param("id") Long id, @Param("qty") int qty);

    /** Trả lại ghế cho suất chiếu (dùng khi huỷ vé). */
    @Modifying
    @Query("update Showtime s set s.availableSeats = s.availableSeats + :qty where s.id = :id")
    int congGhe(@Param("id") Long id, @Param("qty") int qty);
}
