package com.cinema.booking.dto;

import com.cinema.booking.entity.Booking;
import com.cinema.booking.entity.BookingSeat;
import com.cinema.booking.entity.BookingStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response đơn đặt vé dùng chung cho mọi endpoint (api-contract.md mục 10).
 * Frontend đang đọc sẵn các trường này, được thêm trường nhưng đừng đổi tên hay bỏ.
 */
public record BookingResponse(
        Long bookingId,
        BookingStatus status,
        Long totalAmount,
        LocalDateTime expiresAt,
        Long showtimeId,
        String movieTitle,
        String cinemaName,
        String roomName,
        LocalDateTime startTime,
        List<String> seatLabels,
        String ticketCode,
        LocalDateTime createdAt,
        @JsonInclude(JsonInclude.Include.NON_NULL) LocalDateTime paidAt,
        Long userId,
        @JsonInclude(JsonInclude.Include.NON_NULL) PaymentSummary payment
) {

    public static BookingResponse from(Booking b) {
        return from(b, null);
    }

    public static BookingResponse from(Booking b, PaymentSummary payment) {
        return new BookingResponse(
                b.getId(),
                b.getStatus(),
                b.getTotalAmount(),
                b.getExpiresAt(),
                b.getShowtimeId(),
                b.getMovieTitle(),
                b.getCinemaName(),
                b.getRoomName(),
                b.getStartTime(),
                b.getSeats().stream().map(BookingSeat::getSeatLabel).toList(),
                b.getTicketCode(),
                b.getCreatedAt(),
                b.getPaidAt(),
                b.getUserId(),
                payment
        );
    }
}
