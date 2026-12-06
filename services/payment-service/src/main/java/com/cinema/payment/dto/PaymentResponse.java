package com.cinema.payment.dto;

import com.cinema.payment.entity.Payment;
import com.cinema.payment.entity.PaymentMethod;
import com.cinema.payment.entity.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class PaymentResponse {

    private final Long paymentId;
    private final Long bookingId;
    private final Long userId;
    private final PaymentStatus status;
    private final PaymentMethod method;
    private final Long amount;
    private final LocalDateTime createdAt;
    private final String paymentLinkId;
    private final String checkoutUrl;

    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getBookingId(),
                payment.getUserId(),
                payment.getStatus(),
                payment.getMethod(),
                payment.getAmount(),
                payment.getCreatedAt(),
                payment.getPaymentLinkId(),
                payment.getCheckoutUrl());

    }
}