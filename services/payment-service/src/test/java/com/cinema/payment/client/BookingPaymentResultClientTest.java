package com.cinema.payment.client;

import com.cinema.payment.entity.Payment;
import com.cinema.payment.entity.PaymentMethod;
import com.cinema.payment.entity.PaymentProviderType;
import com.cinema.payment.entity.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.POST;

class BookingPaymentResultClientTest {

    @Test
    void postsFinalPaymentResultWithInternalToken() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        BookingPaymentResultClient client = new BookingPaymentResultClient(
                builder, "http://booking-service:8083", "test-internal-token");

        server.expect(requestTo("http://booking-service:8083/internal/bookings/1001/payment-result"))
                .andExpect(method(POST))
                .andExpect(header("X-Internal-Service-Token", "test-internal-token"))
                .andExpect(content().json("""
                        {"paymentId":501,"status":"SUCCESS","method":"BANK_TRANSFER","amount":180000}
                        """))
                .andRespond(withSuccess());

        client.notifyBooking(payment());

        server.verify();
    }

    @Test
    void reportsBookingUnavailableSoWebhookCanBeRetried() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        BookingPaymentResultClient client = new BookingPaymentResultClient(
                builder, "http://booking-service:8083", "test-internal-token");
        server.expect(requestTo("http://booking-service:8083/internal/bookings/1001/payment-result"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> client.notifyBooking(payment()))
                .isInstanceOf(BookingPaymentResultClient.BookingNotificationException.class);

        server.verify();
    }

    private Payment payment() {
        Payment payment = new Payment();
        payment.setId(501L);
        payment.setBookingId(1001L);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setMethod(PaymentMethod.BANK_TRANSFER);
        payment.setProvider(PaymentProviderType.PAYOS);
        payment.setAmount(180000L);
        return payment;
    }
}
