package com.cinema.booking.service;

import com.cinema.booking.client.MovieClient;
import com.cinema.booking.client.PaymentClient;
import com.cinema.booking.client.PaymentRequest;
import com.cinema.booking.client.PaymentResult;
import com.cinema.booking.dto.PayRequest;
import com.cinema.booking.dto.PaymentResultNotification;
import com.cinema.booking.entity.Booking;
import com.cinema.booking.entity.BookingSeat;
import com.cinema.booking.entity.BookingStatus;
import com.cinema.booking.entity.PaymentMethod;
import com.cinema.booking.entity.PaymentStatus;
import com.cinema.booking.repository.BookingRepository;
import com.cinema.booking.repository.BookingSeatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BookingServicePaymentCallbackTest {

    private BookingRepository bookings;
    private PaymentClient paymentClient;
    private BookingService service;
    private TransactionStatus transactionStatus;

    @BeforeEach
    void setUp() {
        bookings = mock(BookingRepository.class);
        paymentClient = mock(PaymentClient.class);
        PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);
        transactionStatus = mock(TransactionStatus.class);
        when(transactionManager.getTransaction(any(TransactionDefinition.class))).thenReturn(transactionStatus);
        service = new BookingService(
                bookings,
                mock(BookingSeatRepository.class),
                mock(MovieClient.class),
                paymentClient,
                transactionManager,
                5,
                8);
    }

    @Test
    void pendingPayOSResultKeepsBookingAndStoresPaymentId() {
        Booking booking = pendingBooking();
        when(bookings.findById(10L)).thenReturn(Optional.of(booking));
        when(bookings.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));
        when(paymentClient.pay(any(PaymentRequest.class))).thenReturn(new PaymentResult(
                501L, 10L, PaymentStatus.PENDING, PaymentMethod.BANK_TRANSFER, 180000L,
                LocalDateTime.now(), "link-501", "https://checkout.example/501"));

        var response = service.pay(10L, 7L, new PayRequest(PaymentMethod.BANK_TRANSFER, null));

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING_PAYMENT);
        assertThat(booking.getPaymentId()).isEqualTo(501L);
        assertThat(booking.getTicketCode()).isNull();
        assertThat(response.payment().status()).isEqualTo(PaymentStatus.PENDING);
        assertThat(response.payment().checkoutUrl()).isEqualTo("https://checkout.example/501");
    }

    @Test
    void successfulCallbackConfirmsAndRepeatedCallbackDoesNotReplaceTicket() {
        Booking booking = pendingBooking();
        booking.setPaymentId(501L);
        when(bookings.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));
        PaymentResultNotification callback = new PaymentResultNotification(
                501L, PaymentStatus.SUCCESS, PaymentMethod.BANK_TRANSFER, 180000L);

        service.applyPaymentResult(10L, callback);
        String ticketCode = booking.getTicketCode();
        LocalDateTime paidAt = booking.getPaidAt();
        service.applyPaymentResult(10L, callback);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(ticketCode).startsWith("CB-10-");
        assertThat(booking.getTicketCode()).isEqualTo(ticketCode);
        assertThat(booking.getPaidAt()).isEqualTo(paidAt);
    }

    @Test
    void failedCallbackCancelsAndReleasesSeatsIdempotently() {
        Booking booking = pendingBooking();
        booking.setPaymentId(501L);
        BookingSeat seat = new BookingSeat();
        seat.setLockKey("show-3-seat-4");
        booking.addSeat(seat);
        when(bookings.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));
        PaymentResultNotification callback = new PaymentResultNotification(
                501L, PaymentStatus.FAILED, PaymentMethod.BANK_TRANSFER, 180000L);

        service.applyPaymentResult(10L, callback);
        service.applyPaymentResult(10L, callback);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(booking.getSeats()).singleElement().extracting(BookingSeat::getLockKey).isNull();
    }

    private Booking pendingBooking() {
        Booking booking = new Booking();
        booking.setId(10L);
        booking.setUserId(7L);
        booking.setTotalAmount(180000L);
        booking.setStatus(BookingStatus.PENDING_PAYMENT);
        booking.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        return booking;
    }
}
