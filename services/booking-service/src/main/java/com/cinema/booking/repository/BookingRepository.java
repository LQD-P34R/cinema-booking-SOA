package com.cinema.booking.repository;

import com.cinema.booking.entity.Booking;
import com.cinema.booking.entity.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("select b from Booking b "
            + "where (:status is null or b.status = :status) "
            + "and (:showtimeId is null or b.showtimeId = :showtimeId) "
            + "order by b.createdAt desc")
    List<Booking> search(@Param("status") BookingStatus status, @Param("showtimeId") Long showtimeId);

    /** Khóa dòng (SELECT ... FOR UPDATE) để thanh toán, hủy, hết hạn không đè lên nhau. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    /** Đơn quá hạn giữ ghế, khóa dòng để job hết hạn xử lý an toàn. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Booking> findByStatusAndExpiresAtBefore(BookingStatus status, LocalDateTime time);
}
