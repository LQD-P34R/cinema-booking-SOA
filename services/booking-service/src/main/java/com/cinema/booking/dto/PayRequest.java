package com.cinema.booking.dto;

import com.cinema.booking.entity.PaymentMethod;
import com.cinema.booking.entity.SimulateResult;
import jakarta.validation.constraints.NotNull;

public record PayRequest(
        @NotNull(message = "Vui lòng chọn phương thức thanh toán") PaymentMethod method,
        SimulateResult simulateResult   // tùy chọn, dùng khi demo
) {
}
