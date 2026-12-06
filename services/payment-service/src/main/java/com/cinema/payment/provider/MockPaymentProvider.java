package com.cinema.payment.provider;

import com.cinema.payment.dto.PaymentRequest;
import com.cinema.payment.entity.PaymentProviderType;
import com.cinema.payment.entity.PaymentStatus;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "payment.provider", havingValue = "mock", matchIfMissing = true)
public class MockPaymentProvider implements PaymentProvider {

    @Override
    public PaymentProviderType type() {
        return PaymentProviderType.MOCK;
    }

    @Override
    public ProviderPaymentResult process(PaymentRequest request, Long providerOrderCode) {
        String result = request.getSimulateResult();

        PaymentStatus status;
        if (result == null || result.isBlank() || "SUCCESS".equals(result)) {
            status = PaymentStatus.SUCCESS;
        } else if ("FAILED".equals(result)) {
            status = PaymentStatus.FAILED;
        } else {
            throw new IllegalArgumentException(
                    "Kết quả mô phỏng chỉ nhận SUCCESS hoặc FAILED");
        }

        return new ProviderPaymentResult(
                status,
                PaymentProviderType.MOCK,
                null,
                null,
                null);
    }
}
