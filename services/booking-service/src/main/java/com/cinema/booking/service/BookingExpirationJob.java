package com.cinema.booking.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Job định kỳ (mặc định 30 giây): đơn PENDING_PAYMENT quá hạn thì chuyển EXPIRED và trả ghế. */
@Component
public class BookingExpirationJob {

    private final BookingService bookingService;

    public BookingExpirationJob(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Scheduled(fixedDelayString = "${cinema.booking.expire-scan-ms:30000}")
    public void run() {
        bookingService.expireOverdue();
    }
}
