package com.cinema.payment.repository;

import com.cinema.payment.entity.Payment;
import com.cinema.payment.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findFirstByBookingIdAndStatusOrderByIdDesc(
            Long bookingId,
            PaymentStatus status);

    Optional<Payment> findFirstByBookingIdOrderByIdDesc(Long bookingId);

    List<Payment> findAllByOrderByIdDesc();

    List<Payment> findAllByStatusOrderByIdDesc(PaymentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.providerOrderCode = :orderCode")
    Optional<Payment> findPayOSPaymentForUpdate(@Param("orderCode") Long orderCode);
}
