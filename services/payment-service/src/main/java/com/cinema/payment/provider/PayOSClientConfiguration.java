package com.cinema.payment.provider;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.payos.PayOS;

@Configuration
@ConditionalOnProperty(name = "payment.provider", havingValue = "payos")
public class PayOSClientConfiguration {

    @Bean
    public PayOS payOS(
            @Value("${payment.payos.client-id:}") String clientId,
            @Value("${payment.payos.api-key:}") String apiKey,
            @Value("${payment.payos.checksum-key:}") String checksumKey) {
        if (clientId.isBlank() || apiKey.isBlank() || checksumKey.isBlank()) {
            throw new IllegalStateException(
                    "PAYOS_CLIENT_ID, PAYOS_API_KEY và PAYOS_CHECKSUM_KEY phải được cấu hình khi PAYMENT_PROVIDER=payos");
        }
        return new PayOS(clientId, apiKey, checksumKey);
    }
}
