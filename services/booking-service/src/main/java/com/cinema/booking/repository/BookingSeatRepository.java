package com.cinema.booking.repository;

import com.cinema.booking.entity.BookingSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface BookingSeatRepository extends JpaRepository<BookingSeat, Long> {

    /** Các ghế (trong danh sách khóa) đang bị giữ hoặc đã bán. */
    List<BookingSeat> findByLockKeyIn(Collection<String> lockKeys);

    /**
     * Ghế không trống của một suất: đơn CONFIRMED (SOLD) hoặc đơn đang chờ thanh toán còn hạn (HELD).
     * Đơn quá hạn nhưng job chưa kịp quét thì coi như đã trống.
     */
    @Query("select bs.seatId as seatId, b.status as status "
            + "from BookingSeat bs join bs.booking b "
            + "where bs.showtimeId = :showtimeId and bs.lockKey is not null "
            + "and (b.status = com.cinema.booking.entity.BookingStatus.CONFIRMED or b.expiresAt > :now)")
    List<SeatHold> findActiveSeats(@Param("showtimeId") Long showtimeId, @Param("now") LocalDateTime now);
}
