package com.cinema.payment.provider;

import com.cinema.payment.dto.PaymentRequest;
import com.cinema.payment.entity.PaymentProviderType;

public interface PaymentProvider {

    PaymentProviderType type();

    ProviderPaymentResult process(PaymentRequest request, Long providerOrderCode);
}
