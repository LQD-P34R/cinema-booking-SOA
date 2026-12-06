package com.cinema.booking.controller;

import com.cinema.booking.dto.PaymentResultNotification;
import com.cinema.booking.dto.BookingResponse;
import com.cinema.booking.exception.ApiException;
import com.cinema.booking.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Endpoint riêng, không đi qua Gateway; yêu cầu shared token cho lời gọi service-to-service. */
@RestController
@RequestMapping("/internal/bookings")
public class InternalBookingController {

    private final BookingService bookingService;
    private final String internalServiceToken;

    public InternalBookingController(
            BookingService bookingService,
            @Value("${internal.service-token:}") String internalServiceToken) {
        this.bookingService = bookingService;
        this.internalServiceToken = internalServiceToken;
    }

    @PostMapping("/{bookingId}/payment-result")
    public BookingResponse receivePaymentResult(
            @PathVariable Long bookingId,
            @RequestHeader(value = "X-Internal-Service-Token", required = false) String suppliedToken,
            @Valid @RequestBody PaymentResultNotification request) {
        if (internalServiceToken.isBlank() || suppliedToken == null
                || !MessageDigest.isEqual(
                        internalServiceToken.getBytes(StandardCharsets.UTF_8),
                        suppliedToken.getBytes(StandardCharsets.UTF_8))) {
            throw ApiException.unauthorized("Thông tin xác thực service nội bộ không hợp lệ");
        }
        return bookingService.applyPaymentResult(bookingId, request);
    }
}
