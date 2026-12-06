package com.cinema.payment.client;

import com.cinema.payment.entity.Payment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Gửi trạng thái cuối cùng sang Booking Service. */
@Component
public class BookingPaymentResultClient {

    private final RestClient restClient;
    private final String internalServiceToken;

    public BookingPaymentResultClient(
            RestClient.Builder builder,
            @Value("${services.booking.url:http://localhost:8083}") String bookingServiceUrl,
            @Value("${internal.service-token:}") String internalServiceToken) {
        this.restClient = builder.baseUrl(bookingServiceUrl).build();
        this.internalServiceToken = internalServiceToken;
    }

    public void notifyBooking(Payment payment) {
        if (internalServiceToken.isBlank()) {
            throw new IllegalStateException("INTERNAL_SERVICE_TOKEN chưa được cấu hình");
        }

        try {
            restClient.post()
                    .uri("/internal/bookings/{bookingId}/payment-result", payment.getBookingId())
                    .header("X-Internal-Service-Token", internalServiceToken)
                    .body(new BookingPaymentResultRequest(
                            payment.getId(), payment.getStatus(), payment.getMethod(), payment.getAmount()))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw new BookingNotificationException("Booking Service chưa xác nhận được kết quả thanh toán", ex);
        }
    }

    public static class BookingNotificationException extends RuntimeException {
        public BookingNotificationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
