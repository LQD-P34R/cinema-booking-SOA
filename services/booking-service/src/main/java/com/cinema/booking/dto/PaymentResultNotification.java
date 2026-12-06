package com.cinema.booking.dto;

import com.cinema.booking.entity.PaymentMethod;
import com.cinema.booking.entity.PaymentStatus;
import jakarta.validation.constraints.NotNull;

/** Kết quả cuối cùng do Payment Service thông báo nội bộ sau webhook đã xác minh. */
public record PaymentResultNotification(
        @NotNull Long paymentId,
        @NotNull PaymentStatus status,
        @NotNull PaymentMethod method,
        @NotNull Long amount) {
}
