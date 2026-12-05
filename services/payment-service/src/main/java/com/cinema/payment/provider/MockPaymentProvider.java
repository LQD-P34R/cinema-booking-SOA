package com.cinema.payment.provider;

import com.cinema.payment.dto.PaymentRequest;
import com.cinema.payment.entity.PaymentStatus;
import org.springframework.stereotype.Component;

@Component
public class MockPaymentProvider implements PaymentProvider {

    @Override
    public PaymentStatus process(PaymentRequest request) {
        String result = request.getSimulateResult();

        if (result == null || result.isBlank() || "SUCCESS".equals(result)) {
            return PaymentStatus.SUCCESS;
        }

        if ("FAILED".equals(result)) {
            return PaymentStatus.FAILED;
        }

        throw new IllegalArgumentException(
                "Kết quả mô phỏng chỉ nhận SUCCESS hoặc FAILED");
    }
}