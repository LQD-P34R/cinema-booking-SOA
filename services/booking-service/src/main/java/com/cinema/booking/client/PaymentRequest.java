package com.cinema.booking.client;

import com.cinema.booking.entity.PaymentMethod;
import com.cinema.booking.entity.SimulateResult;
import com.fasterxml.jackson.annotation.JsonInclude;

/** Body gửi tới POST /internal/payments (api-contract.md mục 5). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PaymentRequest(
        Long bookingId,
        Long userId,
        Long amount,
        PaymentMethod method,
        SimulateResult simulateResult
) {
}
