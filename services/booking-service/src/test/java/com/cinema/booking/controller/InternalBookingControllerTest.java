package com.cinema.booking.controller;

import com.cinema.booking.dto.PaymentResultNotification;
import com.cinema.booking.entity.PaymentMethod;
import com.cinema.booking.entity.PaymentStatus;
import com.cinema.booking.exception.ApiException;
import com.cinema.booking.service.BookingService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class InternalBookingControllerTest {

    private final BookingService bookingService = mock(BookingService.class);
    private final InternalBookingController controller = new InternalBookingController(bookingService, "test-secret");
    private final PaymentResultNotification request = new PaymentResultNotification(
            501L, PaymentStatus.SUCCESS, PaymentMethod.BANK_TRANSFER, 180000L);

    @Test
    void rejectsMissingOrIncorrectInternalToken() {
        assertThatThrownBy(() -> controller.receivePaymentResult(1001L, null, request))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("xác thực");
        assertThatThrownBy(() -> controller.receivePaymentResult(1001L, "wrong-secret", request))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("xác thực");

        verifyNoInteractions(bookingService);
    }

    @Test
    void acceptsInternalTokenAndDelegatesResult() {
        controller.receivePaymentResult(1001L, "test-secret", request);

        verify(bookingService).applyPaymentResult(1001L, request);
    }
}
