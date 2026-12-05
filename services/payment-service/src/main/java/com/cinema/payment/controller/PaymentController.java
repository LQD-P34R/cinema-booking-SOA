package com.cinema.payment.controller;

import com.cinema.payment.dto.PaymentRequest;
import com.cinema.payment.dto.PaymentResponse;
import com.cinema.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.cinema.payment.entity.PaymentStatus;
import com.cinema.payment.security.AuthHelper;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/internal/payments")
    public ResponseEntity<PaymentResponse> createPayment(
            @Valid @RequestBody PaymentRequest request) {
        PaymentResponse response = paymentService.createPayment(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/api/payments")
    public List<PaymentResponse> getPayments(
            @RequestParam(required = false) PaymentStatus status,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        AuthHelper.requireAdmin(role);
        return paymentService.getPayments(status);
    }

    @GetMapping("/api/payments/booking/{bookingId}")
    public PaymentResponse getPaymentByBooking(
            @PathVariable Long bookingId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        if (userId == null || role == null || role.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Thiếu thông tin người dùng từ API Gateway");
        }

        return paymentService.getPaymentByBooking(bookingId, userId, role);
    }
}