package com.cinema.booking.dto;

import com.cinema.booking.entity.SeatState;

import java.util.List;

public record SeatStatusResponse(Long showtimeId, List<Item> seats) {

    public record Item(Long seatId, SeatState status) {
    }
}
