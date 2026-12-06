package com.cinema.booking.client;

import com.cinema.booking.entity.PaymentMethod;
import com.cinema.booking.entity.PaymentStatus;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

/**
 * Phản hồi từ Payment Service; bỏ qua các trường bổ sung như userId trong admin
 * API.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PaymentResult(
                Long paymentId,
                Long bookingId,
                PaymentStatus status,
                PaymentMethod method,
                Long amount,
                LocalDateTime createdAt,
                String paymentLinkId,
                String checkoutUrl

) {
}
