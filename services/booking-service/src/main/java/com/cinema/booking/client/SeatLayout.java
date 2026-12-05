package com.cinema.booking.client;

import java.util.List;

/** Phản hồi của GET /api/showtimes/{id}/seats bên Movie Service (cấu trúc ghế và giá cho suất này). */
public record SeatLayout(Long showtimeId, Long roomId, String roomName, List<SeatInfo> seats) {

    public record SeatInfo(Long id, String row, Integer number, String label, String type, Long price) {
    }
}
