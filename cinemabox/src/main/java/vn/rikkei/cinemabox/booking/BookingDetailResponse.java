package vn.rikkei.cinemabox.booking;

import java.time.LocalDateTime;

public class BookingDetailResponse {
    private Long id;
    private String customerName;
    private String movieTitle;
    private LocalDateTime startTime;
    private Integer quantity;
    private Long totalAmount;
    private String status;

    // Constructors
    public BookingDetailResponse() {}

    public BookingDetailResponse(Long id, String customerName, String movieTitle, LocalDateTime startTime, Integer quantity, Long totalAmount, String status) {
        this.id = id;
        this.customerName = customerName;
        this.movieTitle = movieTitle;
        this.startTime = startTime;
        this.quantity = quantity;
        this.totalAmount = totalAmount;
        this.status = status;
    }

    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }
    public String getCustomerName() {
        return customerName;
    }
    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }
    public String getMovieTitle() {
        return movieTitle;
    }
    public void setMovieTitle(String movieTitle) {
        this.movieTitle = movieTitle;
    }
    public LocalDateTime getStartTime() {
        return startTime;
    }
    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }
    public Integer getQuantity() {
        return quantity;
    }
    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
    public Long getTotalAmount() {
        return totalAmount;
    }
    public void setTotalAmount(Long totalAmount) {
        this.totalAmount = totalAmount;
    }
    public String getStatus() {
        return status;
    }
    public void setStatus(String status) {
        this.status = status;
    }

    public void setShowtimeStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public void setCustomerEmail(String email) {
    }
}