package com.cinema.booking.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Một ghế trong một đơn.
 *
 * CHỐNG ĐẶT TRÙNG: cột lock_key = "showtimeId:seatId" có ràng buộc UNIQUE. Khi ghế đang HELD hoặc SOLD,
 * lock_key có giá trị nên không ai chèn thêm được cùng ghế. Khi hủy, hết hạn hoặc thanh toán thất bại,
 * lock_key được đặt NULL (MySQL cho phép nhiều NULL trong cột UNIQUE) để ghế trống trở lại.
 */
@Entity
@Table(name = "booking_seats",
        uniqueConstraints = @UniqueConstraint(name = "uk_booking_seat_lock", columnNames = "lock_key"))
@Getter
@Setter
public class BookingSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @Column(nullable = false)
    private Long showtimeId;

    @Column(nullable = false)
    private Long seatId;

    @Column(nullable = false, length = 10)
    private String seatLabel;

    @Column(nullable = false)
    private Long price;

    @Column(name = "lock_key", length = 64)
    private String lockKey;

    public static String lockKeyOf(Long showtimeId, Long seatId) {
        return showtimeId + ":" + seatId;
    }
}
