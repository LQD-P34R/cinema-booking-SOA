package com.cinema.payment.provider;

import com.cinema.payment.dto.PaymentRequest;
import com.cinema.payment.entity.PaymentMethod;
import com.cinema.payment.entity.PaymentProviderType;
import com.cinema.payment.entity.PaymentStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import vn.payos.PayOS;
import vn.payos.model.v2.paymentRequests.CreatePaymentLinkRequest;
import vn.payos.model.v2.paymentRequests.CreatePaymentLinkResponse;

@Component
@ConditionalOnProperty(name = "payment.provider", havingValue = "payos")
public class PayOSPaymentProvider implements PaymentProvider {

    private final PayOS payOS;
    private final String returnUrl;
    private final String cancelUrl;

    public PayOSPaymentProvider(
            PayOS payOS,
            @Value("${payment.payos.return-url}") String returnUrl,
            @Value("${payment.payos.cancel-url}") String cancelUrl) {
        this.payOS = payOS;
        this.returnUrl = returnUrl;
        this.cancelUrl = cancelUrl;
    }

    @Override
    public PaymentProviderType type() {
        return PaymentProviderType.PAYOS;
    }

    @Override
    public ProviderPaymentResult process(PaymentRequest request, Long providerOrderCode) {
        if (request.getMethod() != PaymentMethod.BANK_TRANSFER) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "payOS hiện chỉ hỗ trợ phương thức chuyển khoản ngân hàng");
        }

        CreatePaymentLinkRequest payOSRequest = CreatePaymentLinkRequest.builder()
                .orderCode(providerOrderCode)
                .amount(request.getAmount())
                .description("CB" + providerOrderCode)
                .returnUrl(returnUrl)
                .cancelUrl(cancelUrl)
                .build();

        try {
            CreatePaymentLinkResponse payOSResponse = payOS.paymentRequests().create(payOSRequest);
            if (payOSResponse.getPaymentLinkId() == null || payOSResponse.getCheckoutUrl() == null) {
                throw new IllegalStateException("payOS không trả paymentLinkId hoặc checkoutUrl");
            }

            return new ProviderPaymentResult(
                    PaymentStatus.PENDING,
                    PaymentProviderType.PAYOS,
                    providerOrderCode,
                    payOSResponse.getPaymentLinkId(),
                    payOSResponse.getCheckoutUrl());
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Không thể tạo link thanh toán payOS, vui lòng thử lại",
                    ex);
        }
    }
}
