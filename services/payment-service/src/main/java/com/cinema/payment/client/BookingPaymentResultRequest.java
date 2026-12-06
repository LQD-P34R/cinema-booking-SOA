package com.cinema.payment.client;

import com.cinema.payment.entity.PaymentMethod;
import com.cinema.payment.entity.PaymentStatus;

public record BookingPaymentResultRequest(
        Long paymentId,
        PaymentStatus status,
        PaymentMethod method,
        Long amount) {
}
