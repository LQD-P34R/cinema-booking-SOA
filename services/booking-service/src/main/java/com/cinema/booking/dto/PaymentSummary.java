package com.cinema.booking.dto;

import com.cinema.booking.entity.PaymentMethod;
import com.cinema.booking.entity.PaymentStatus;

public record PaymentSummary(
        Long paymentId,
        PaymentStatus status,
        PaymentMethod method,
        Long amount,
        String paymentLinkId,
        String checkoutUrl) {
}