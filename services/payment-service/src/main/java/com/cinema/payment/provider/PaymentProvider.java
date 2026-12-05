package com.cinema.payment.provider;

import com.cinema.payment.dto.PaymentRequest;
import com.cinema.payment.entity.PaymentStatus;

public interface PaymentProvider {

    PaymentStatus process(PaymentRequest request);
}