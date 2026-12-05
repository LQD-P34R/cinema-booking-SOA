package com.cinema.booking.repository;

import com.cinema.booking.entity.BookingStatus;

/** Kết quả truy vấn ghế đang bị chiếm (projection). */
public interface SeatHold {
    Long getSeatId();

    BookingStatus getStatus();
}
