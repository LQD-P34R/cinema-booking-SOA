package com.cinema.payment.repository;

import com.cinema.payment.entity.Payment;
import com.cinema.payment.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findFirstByBookingIdAndStatusOrderByIdDesc(
            Long bookingId,
            PaymentStatus status);

    Optional<Payment> findFirstByBookingIdOrderByIdDesc(Long bookingId);

    List<Payment> findAllByOrderByIdDesc();

    List<Payment> findAllByStatusOrderByIdDesc(PaymentStatus status);
}