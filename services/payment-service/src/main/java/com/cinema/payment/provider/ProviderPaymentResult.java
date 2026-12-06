package com.cinema.payment.provider;

import com.cinema.payment.entity.PaymentProviderType;
import com.cinema.payment.entity.PaymentStatus;

public record ProviderPaymentResult(
        PaymentStatus status,
        PaymentProviderType provider,
        Long providerOrderCode,
        String paymentLinkId,
        String checkoutUrl) {
}