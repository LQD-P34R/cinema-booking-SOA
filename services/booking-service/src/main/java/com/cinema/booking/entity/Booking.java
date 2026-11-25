package com.cinema.booking.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bookings")
@Getter
@Setter
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Long showtimeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status;

    /** Tổng tiền VND. */
    @Column(nullable = false)
    private Long totalAmount;

    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;

    @Column(length = 30)
    private String ticketCode;

    // Chụp lại thông tin suất chiếu lúc đặt, vì không được đọc database của Movie Service
    private String movieTitle;
    private String cinemaName;
    private String roomName;
    private LocalDateTime startTime;

    // Kết quả thanh toán (Payment Service giữ bản gốc)
    private Long paymentId;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PaymentMethod paymentMethod;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<BookingSeat> seats = new ArrayList<>();

    public void addSeat(BookingSeat seat) {
        seat.setBooking(this);
        seats.add(seat);
    }

    /** Giải phóng ghế: bỏ khóa duy nhất để người khác đặt lại được. */
    public void releaseSeats() {
        seats.forEach(s -> s.setLockKey(null));
    }
}
