package com.cinema.payment.service;

import com.cinema.payment.client.BookingPaymentResultClient;
import com.cinema.payment.entity.Payment;
import com.cinema.payment.entity.PaymentMethod;
import com.cinema.payment.entity.PaymentProviderType;
import com.cinema.payment.entity.PaymentStatus;
import com.cinema.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import vn.payos.PayOS;
import vn.payos.model.webhooks.Webhook;
import vn.payos.model.webhooks.WebhookData;
import vn.payos.service.blocking.webhooks.WebhooksService;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PayOSWebhookServiceTest {

    private PayOS payOS;
    private WebhooksService webhooks;
    private PaymentRepository payments;
    private BookingPaymentResultClient bookingClient;
    private PayOSWebhookService service;
    private Payment payment;
    private Webhook webhook;

    @BeforeEach
    void setUp() {
        payOS = mock(PayOS.class);
        webhooks = mock(WebhooksService.class);
        payments = mock(PaymentRepository.class);
        bookingClient = mock(BookingPaymentResultClient.class);
        when(payOS.webhooks()).thenReturn(webhooks);
        service = new PayOSWebhookService(payOS, payments, bookingClient);

        payment = new Payment();
        payment.setId(501L);
        payment.setBookingId(1001L);
        payment.setProvider(PaymentProviderType.PAYOS);
        payment.setProviderOrderCode(501L);
        payment.setPaymentLinkId("link-501");
        payment.setAmount(180000L);
        payment.setMethod(PaymentMethod.BANK_TRANSFER);
        payment.setStatus(PaymentStatus.PENDING);

        webhook = new Webhook();
        webhook.setSuccess(true);
    }

    @Test
    void verifiedSuccessUpdatesPaymentAndNotifiesBooking() {
        WebhookData verifiedData = data(180000L);
        when(webhooks.verify(webhook)).thenReturn(verifiedData);
        when(payments.findPayOSPaymentForUpdate(501L)).thenReturn(Optional.of(payment));

        service.handle(webhook);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        verify(payments).save(payment);
        verify(bookingClient).notifyBooking(payment);
    }

    @Test
    void mismatchDoesNotChangePaymentOrNotifyBooking() {
        when(webhooks.verify(webhook)).thenReturn(data(999L));
        when(payments.findPayOSPaymentForUpdate(501L)).thenReturn(Optional.of(payment));

        assertThatThrownBy(() -> service.handle(webhook))
                .isInstanceOf(ResponseStatusException.class);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        verify(payments, never()).save(payment);
        verify(bookingClient, never()).notifyBooking(payment);
    }

    @Test
    void duplicateVerifiedWebhookResendsFinalStateToBookingIdempotently() {
        payment.setStatus(PaymentStatus.SUCCESS);
        when(webhooks.verify(webhook)).thenReturn(data(180000L));
        when(payments.findPayOSPaymentForUpdate(501L)).thenReturn(Optional.of(payment));

        service.handle(webhook);

        verify(bookingClient).notifyBooking(payment);
        verify(payments, never()).save(payment);
    }

    @Test
    void acknowledgesVerifiedPayOSWebhookForUnknownOrderCode() {
        WebhookData sample = data(3000L);
        sample.setOrderCode(123L);
        when(webhooks.verify(webhook)).thenReturn(sample);
        when(payments.findPayOSPaymentForUpdate(123L)).thenReturn(Optional.empty());

        service.handle(webhook);

        verify(payments, never()).save(payment);
        verify(bookingClient, never()).notifyBooking(payment);
    }

    private WebhookData data(Long amount) {
        WebhookData data = new WebhookData();
        data.setOrderCode(501L);
        data.setAmount(amount);
        data.setCode("00");
        data.setPaymentLinkId("link-501");
        return data;
    }
}
