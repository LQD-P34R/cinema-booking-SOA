package com.cinema.payment.service;

import com.cinema.payment.entity.Payment;
import com.cinema.payment.entity.PaymentProviderType;
import com.cinema.payment.entity.PaymentStatus;
import com.cinema.payment.repository.PaymentRepository;
import com.cinema.payment.client.BookingPaymentResultClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.payos.PayOS;
import vn.payos.model.webhooks.Webhook;
import vn.payos.model.webhooks.WebhookData;

@Service
@ConditionalOnProperty(name = "payment.provider", havingValue = "payos")
public class PayOSWebhookService {

    private final PayOS payOS;
    private final PaymentRepository paymentRepository;
    private final BookingPaymentResultClient bookingPaymentResultClient;

    public PayOSWebhookService(
            PayOS payOS,
            PaymentRepository paymentRepository,
            BookingPaymentResultClient bookingPaymentResultClient) {
        this.payOS = payOS;
        this.paymentRepository = paymentRepository;
        this.bookingPaymentResultClient = bookingPaymentResultClient;
    }

    @Transactional
    public void handle(Webhook webhook) {
        if (webhook == null) {
            throw badRequest("Webhook payOS không hợp lệ");
        }

        final WebhookData data;
        try {
            // SDK xác minh chữ ký trước khi dữ liệu được dùng để đổi trạng thái.
            data = payOS.webhooks().verify(webhook);
        } catch (Exception ex) {
            throw badRequest("Chữ ký webhook payOS không hợp lệ");
        }

        if (data == null || data.getOrderCode() == null || data.getAmount() == null) {
            throw badRequest("Webhook payOS thiếu mã đơn hoặc số tiền");
        }

        Payment payment = paymentRepository.findPayOSPaymentForUpdate(data.getOrderCode())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy giao dịch payOS tương ứng"));

        if (payment.getProvider() != PaymentProviderType.PAYOS
                || !payment.getProviderOrderCode().equals(data.getOrderCode())
                || !payment.getAmount().equals(data.getAmount())
                || (data.getPaymentLinkId() != null && payment.getPaymentLinkId() != null
                    && !payment.getPaymentLinkId().equals(data.getPaymentLinkId()))) {
            throw badRequest("Thông tin webhook không khớp giao dịch");
        }

        // Webhook retry vẫn gửi lại trạng thái hiện đã chốt để sửa trường hợp lần gọi
        // Booking Service trước đó bị lỗi. Booking Service xử lý callback idempotent.
        if (payment.getStatus() != PaymentStatus.PENDING) {
            bookingPaymentResultClient.notifyBooking(payment);
            return;
        }

        boolean paid = Boolean.TRUE.equals(webhook.getSuccess())
                && "00".equals(data.getCode());
        payment.setStatus(paid ? PaymentStatus.SUCCESS : PaymentStatus.FAILED);
        paymentRepository.save(payment);
        // Nếu Booking Service chưa nhận được, ném lỗi để rollback Payment và yêu cầu
        // PayOS retry webhook. Callback phía Booking chịu được việc gọi lặp.
        bookingPaymentResultClient.notifyBooking(payment);
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
