package com.cinema.payment.service;

import com.cinema.payment.dto.PaymentRequest;
import com.cinema.payment.dto.PaymentResponse;
import com.cinema.payment.entity.Payment;
import com.cinema.payment.entity.PaymentStatus;
import com.cinema.payment.provider.PaymentProvider;
import com.cinema.payment.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.jdbc.core.JdbcTemplate;
import com.cinema.payment.provider.ProviderPaymentResult;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentProvider paymentProvider;
    private final JdbcTemplate jdbcTemplate;

    public PaymentService(
            PaymentRepository paymentRepository,
            PaymentProvider paymentProvider,
            JdbcTemplate jdbcTemplate) {
        this.paymentRepository = paymentRepository;
        this.paymentProvider = paymentProvider;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public PaymentResponse createPayment(PaymentRequest request) {
        String lockName = "payment_booking_" + request.getBookingId();

        Integer acquired = jdbcTemplate.queryForObject(
                "SELECT GET_LOCK(?, 10)",
                Integer.class,
                lockName);

        if (!Integer.valueOf(1).equals(acquired)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Đơn đang được xử lý thanh toán, vui lòng thử lại");
        }

        try {
            var existingPayment = paymentRepository
                    .findFirstByBookingIdAndStatusOrderByIdDesc(
                            request.getBookingId(),
                            PaymentStatus.SUCCESS);

            if (existingPayment.isPresent()) {
                return PaymentResponse.from(existingPayment.get());
            }

            var pendingPayment = paymentRepository
                    .findFirstByBookingIdAndStatusOrderByIdDesc(
                            request.getBookingId(),
                            PaymentStatus.PENDING);

            if (pendingPayment.isPresent()
                    && pendingPayment.get().getProvider() == paymentProvider.type()
                    && pendingPayment.get().getCheckoutUrl() != null) {
                return PaymentResponse.from(pendingPayment.get());
            }

            Payment payment = new Payment();
            payment.setBookingId(request.getBookingId());
            payment.setUserId(request.getUserId());
            payment.setAmount(request.getAmount());
            payment.setMethod(request.getMethod());
            payment.setStatus(PaymentStatus.PENDING);
            payment.setProvider(paymentProvider.type());

            // Dùng ID Payment làm orderCode để payOS nhận mã duy nhất; Payment phải có ID trước khi tạo link.
            payment = paymentRepository.saveAndFlush(payment);

            ProviderPaymentResult providerResult = paymentProvider.process(request, payment.getId());
            payment.setProviderOrderCode(providerResult.providerOrderCode());
            payment.setStatus(providerResult.status());
            payment.setProvider(providerResult.provider());
            payment.setPaymentLinkId(providerResult.paymentLinkId());
            payment.setCheckoutUrl(providerResult.checkoutUrl());

            Payment savedPayment = paymentRepository.saveAndFlush(payment);

            return PaymentResponse.from(savedPayment);
        } finally {
            jdbcTemplate.queryForObject(
                    "SELECT RELEASE_LOCK(?)",
                    Integer.class,
                    lockName);
        }
    }

    public List<PaymentResponse> getPayments(PaymentStatus status) {
        var payments = status == null
                ? paymentRepository.findAllByOrderByIdDesc()
                : paymentRepository.findAllByStatusOrderByIdDesc(status);

        return payments.stream()
                .map(PaymentResponse::from)
                .toList();
    }

    public PaymentResponse getPaymentByBooking(
            Long bookingId,
            Long userId,
            String role) {
        Payment payment = paymentRepository
                .findFirstByBookingIdOrderByIdDesc(bookingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy giao dịch cho đơn đặt vé này"));

        boolean isAdmin = "ADMIN".equalsIgnoreCase(role);
        boolean isOwner = payment.getUserId().equals(userId);

        if (!isAdmin && !isOwner) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Bạn không có quyền xem giao dịch này");
        }

        return PaymentResponse.from(payment);
    }
}
