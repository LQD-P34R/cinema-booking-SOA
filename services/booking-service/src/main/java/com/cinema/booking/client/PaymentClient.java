package com.cinema.booking.client;

import com.cinema.booking.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Gọi Payment Service qua đường nội bộ /internal/** (không đi qua Gateway). */
@Component
public class PaymentClient {

    private final RestClient rest;

    public PaymentClient(RestClient.Builder builder, @Value("${services.payment.url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(10000);
        this.rest = builder.baseUrl(baseUrl).requestFactory(factory).build();
    }

    /**
     * Tạo giao dịch. Payment Service tự chống lặp theo bookingId.
     * Nếu không gọi được thì ném 503 và KHÔNG đổi trạng thái đơn (khách có thể thử lại trong thời gian giữ ghế).
     */
    public PaymentResult pay(PaymentRequest request) {
        try {
            PaymentResult result = rest.post()
                    .uri("/internal/payments")
                    .body(request)
                    .retrieve()
                    .body(PaymentResult.class);
            if (result == null || result.status() == null) {
                throw ApiException.serviceUnavailable("Dịch vụ thanh toán trả về dữ liệu không hợp lệ");
            }
            return result;
        } catch (RestClientException e) {
            throw ApiException.serviceUnavailable("Dịch vụ thanh toán tạm thời không khả dụng, vui lòng thử lại");
        }
    }
}
