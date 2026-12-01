# Bài làm CinemaBox – Database + Backend

Họ tên:
Mã sinh viên:
Lớp:

## Pha 1 (không dùng AI)

Tự đánh dấu phần đã xong trước mốc 1 (chỉ để GV tham khảo, không thay cho kết quả chấm):

- [ ] I1  - [ ] I2  - [ ] I3  - [ ] Endpoint GET /api/bookings/{id}
- [ ] F1  - [ ] F2  - [ ] F3  - [ ] API khách hàng (tạo, xem, danh sách, validate, lỗi)

Ghi chú (nếu có):

## Pha 2 (được dùng AI)

Tự đánh dấu Pha 2:

- [x] POST /api/bookings  - [x] Chống bán vượt khi đồng thời  - [x] Test (có test hoàn tác khi thanh toán lỗi)
- [x] Nâng cao a) huỷ vé  - [x] b) CHECK trong CSDL  - [x] c) test đồng thời  - [x] d) đồng thời lẫn thanh toán lỗi

Các tệp của Pha 2: `booking/BookingOrderController`, `booking/BookingOrderService`, `booking/CreateBookingRequest`,
`booking/BookingResponse`, `common/ApiException`, thêm phương thức vào `BookingRepository`, `ShowtimeRepository`,
thêm handler vào `GlobalExceptionHandler`, thêm CHECK vào `schema.sql`, test `src/test/java/.../booking/DatVeApiTest`.
Không sửa các tệp của Pha 1.

### Cách bạn chống bán vượt số ghế khi nhiều người đặt cùng lúc

Trừ ghế bằng **một câu UPDATE có điều kiện**: `update showtimes set available_seats = available_seats - :qty
where id = :id and available_seats >= :qty` (`ShowtimeRepository.truGheNeuConDu`). Nếu trả về 0 dòng thì
không đủ ghế → 409 NOT_ENOUGH_SEATS. Câu UPDATE giữ khoá dòng của suất chiếu tới khi transaction kết thúc,
nên các request cùng suất chiếu phải xếp hàng; request đến sau được kiểm tra lại điều kiện trên số ghế
**mới nhất** (kể cả số ghế vừa được trả lại do request trước bị từ chối thanh toán), nên chỉ trả 409 khi thật sự
hết ghế. Chọn cách này thay vì "đọc số ghế → kiểm tra trong Java → ghi lại" vì cách đó có khoảng hở giữa đọc và ghi
(hai request cùng đọc thấy còn ghế). Thêm một lớp bảo vệ cuối trong CSDL: `CHECK (available_seats >= 0)`.
Kiểm chứng bằng test `nhieuNguoiDatCungLucKhongBanVuot` (25 request cùng lúc vào suất 10 ghế → đúng 10 vé 201,
15 vé 409, ghế còn 0) và `dongThoiLanThanhToanLoi`.

Đánh đổi: khoá dòng suất chiếu được giữ trong lúc gọi cổng thanh toán (~80 ms), nên các request **cùng một suất**
chạy tuần tự (suất khác nhau vẫn song song). Chấp nhận được với quy mô bài, và nhờ vậy request bị từ chối thanh toán
không "chiếm tạm" ghế làm request hợp lệ bị 409 oan.

### Cách bạn hoàn tác khi thanh toán lỗi

Trừ ghế, gọi `PaymentGateway.charge(...)` và lưu vé nằm trong **cùng một transaction** (`@Transactional` ở
`BookingOrderService.datVe`). Thứ tự: trừ ghế (ghi xuống CSDL ngay) → thanh toán → lưu vé CONFIRMED kèm `payment_ref`.
Nếu cổng thanh toán ném `PaymentFailedException` (RuntimeException), Spring rollback toàn bộ transaction: số ghế
trở về như cũ và chưa có dòng vé nào được ghi; `GlobalExceptionHandler` trả 402 PAYMENT_FAILED. Vì vé chỉ được lưu
sau khi thanh toán thành công nên vé CONFIRMED nào cũng có `payment_ref`.
Kiểm chứng bằng test `thanhToanBiTuChoiThiHoanTacDuLieu`: ghế đã bị trừ trong CSDL trước khi gọi cổng thanh toán,
sau khi bị từ chối thì ghế vẫn đúng 10 và không có vé nào của suất đó.

### Test bạn đã viết (tên lớp, tên test, mỗi test kiểm tra điều gì)

Lớp `vn.rikkei.cinemabox.booking.DatVeApiTest` (chạy server thật cổng ngẫu nhiên, CSDL H2 riêng `cinemabox_test`,
mỗi test tự tạo suất chiếu/khách mới nên không phụ thuộc nhau):

| Test | Kiểm tra |
|---|---|
| `datVeThanhCong` | 201, đủ 8 trường, totalAmount đúng, paymentRef dạng PAY-…, createdAt dạng yyyy-MM-ddTHH:mm:ss, ghế bị trừ đúng |
| `khachGoldDuocGiam15PhanTram` | GOLD giảm 15% và làm tròn xuống (99.999 → 84.999) |
| `thanhToanBiTuChoiThiHoanTacDuLieu` | 402 PAYMENT_FAILED, ghế giữ nguyên, không có vé nào được lưu |
| `dungBangHanMucVanThanhToanDuoc` | Biên: đúng 1.000.000 đồng vẫn thanh toán được |
| `khongDuGheTra409` | 409 NOT_ENOUGH_SEATS không đổi dữ liệu; đặt vừa đủ ghế cuối được; hết ghế thì 409 |
| `duLieuSaiTra400` | Thiếu trường, quantity 0/9/-1, quantity sai kiểu → 400 VALIDATION_FAILED, details đúng tên trường, không tạo vé |
| `bodyKhongPhaiJsonTra400` | Body hỏng → 400 BAD_REQUEST đúng định dạng lỗi chung, không phải 500 |
| `khachHoacSuatKhongTonTaiTra404` | Khách / suất chiếu không tồn tại → 404 NOT_FOUND |
| `nhieuNguoiDatCungLucKhongBanVuot` | 25 request cùng lúc vào suất 10 ghế: đúng 10 × 201, 15 × 409, ghế không âm, bất biến số ghế đúng |
| `dongThoiLanThanhToanLoi` | 6 request hợp lệ + 6 request bị từ chối cùng lúc: mọi request hợp lệ đều 201, request lỗi 402/409, bất biến đúng |
| `huyVe` | Huỷ vé CONFIRMED → 200 CANCELLED, trả ghế; huỷ lần 2 → 409 INVALID_STATE; không tồn tại → 404; id sai kiểu → 400 |
| `huyCungLucChiTraGheMotLan` | 8 request huỷ cùng một vé cùng lúc: chỉ 1 × 200, 7 × 409, ghế chỉ được trả một lần |
| `csdlKhongChoGheAm` | CHECK constraint chặn `available_seats = -1` ngay trong CSDL |

"Bất biến" = số ghế ban đầu = ghế còn lại + tổng quantity vé CONFIRMED, ghế ≥ 0, mọi vé CONFIRMED có payment_ref.

### Nhật ký dùng AI

| # | Bạn hỏi AI điều gì | AI gợi ý gì | Bạn giữ / sửa / bỏ, vì sao |
|---|---|---|---|
| 1 | Cách chống bán vượt ghế khi nhiều người đặt cùng lúc | 3 hướng: (a) khoá bi quan `SELECT … FOR UPDATE` rồi trừ ghế; (b) UPDATE có điều kiện `available_seats >= qty`; (c) giữ ghế → commit → thanh toán → nếu lỗi thì cộng trả ghế (bù trừ) | **Giữ (b)**: một câu lệnh, không có khoảng hở đọc–ghi, không phụ thuộc cách H2 trả dữ liệu sau `FOR UPDATE`. **Bỏ (c)**: trong lúc request lỗi đang giữ tạm ghế, request hợp lệ có thể bị 409 oan, trái yêu cầu "chỉ 409 khi thật sự hết ghế". Kiểm chứng: test `nhieuNguoiDatCungLucKhongBanVuot` và `dongThoiLanThanhToanLoi` chạy xanh. |
| 2 | Hoàn tác khi thanh toán lỗi thế nào | Gói trừ ghế + thanh toán + lưu vé trong một `@Transactional`; ném RuntimeException để rollback | **Giữ**, và **sửa** thứ tự: lưu vé *sau* khi thanh toán thành công để vé CONFIRMED luôn có payment_ref. Kiểm chứng: test `thanhToanBiTuChoiThiHoanTacDuLieu` (ghế đã bị trừ trong CSDL trước khi gọi cổng, sau lỗi vẫn nguyên). |
| 3 | Viết test đồng thời bằng MockMvc được không | Dùng MockMvc với nhiều luồng | **Sửa**: dùng `@SpringBootTest(RANDOM_PORT)` + `TestRestTemplate` để gửi HTTP thật qua Tomcat, vì MockMvc không đảm bảo an toàn khi gọi song song; dùng CSDL H2 riêng cho lớp test để không ảnh hưởng `TuKiemTraTest`. |
| 4 | Huỷ vé đồng thời có bị trả ghế hai lần không | Đổi trạng thái bằng UPDATE có điều kiện `status = 'CONFIRMED'`, chỉ trả ghế khi cập nhật được 1 dòng | **Giữ**. Kiểm chứng: test `huyCungLucChiTraGheMotLan` (8 request huỷ cùng lúc → đúng 1 thành công, ghế chỉ cộng một lần). |
| 5 | Lỗi `"quantity": "abc"` trả mã gì | Mặc định Spring ném HttpMessageNotReadableException → rơi vào handler chung thành 500 | **Sửa**: thêm handler; nếu JSON hợp lệ nhưng một trường sai kiểu thì trả 400 VALIDATION_FAILED có tên trường, body hỏng thì 400 BAD_REQUEST. Kiểm chứng: test `duLieuSaiTra400`, `bodyKhongPhaiJsonTra400`. |
