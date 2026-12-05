package com.cinema.booking.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreateBookingRequest(
        @NotNull(message = "Thiếu showtimeId") Long showtimeId,
        @NotEmpty(message = "Vui lòng chọn ít nhất một ghế") List<@NotNull(message = "seatId không hợp lệ") Long> seatIds
) {
}
