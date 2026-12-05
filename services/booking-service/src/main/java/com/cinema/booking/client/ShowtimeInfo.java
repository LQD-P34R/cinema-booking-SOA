package com.cinema.booking.client;

import java.time.LocalDateTime;

/** Phản hồi của GET /api/showtimes/{id} bên Movie Service. */
public record ShowtimeInfo(
        Long id,
        Long movieId,
        String movieTitle,
        Long cinemaId,
        String cinemaName,
        Long roomId,
        String roomName,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Long basePrice
) {
}
