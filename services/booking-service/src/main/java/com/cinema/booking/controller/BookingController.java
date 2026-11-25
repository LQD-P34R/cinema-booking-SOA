package com.cinema.booking.controller;

import com.cinema.booking.dto.*;
import com.cinema.booking.entity.BookingStatus;
import com.cinema.booking.security.AuthHelper;
import com.cinema.booking.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Các endpoint của Booking Service, khớp docs/api-contract.md mục 4. */
@RestController
@RequestMapping("/api")
public class BookingController {

    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    /** Công khai: chỉ trả ghế HELD và SOLD. */
    @GetMapping("/showtimes/{id}/seat-status")
    public SeatStatusResponse seatStatus(@PathVariable Long id) {
        return service.getSeatStatus(id);
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(
            @RequestHeader(value = AuthHelper.USER_ID_HEADER, required = false) String userIdHeader,
            @Valid @RequestBody CreateBookingRequest request) {
        return service.create(AuthHelper.requireUserId(userIdHeader), request);
    }

    @GetMapping("/bookings/my")
    public List<BookingResponse> my(
            @RequestHeader(value = AuthHelper.USER_ID_HEADER, required = false) String userIdHeader) {
        return service.myBookings(AuthHelper.requireUserId(userIdHeader));
    }

    @GetMapping("/bookings/{id}")
    public BookingResponse get(
            @RequestHeader(value = AuthHelper.USER_ID_HEADER, required = false) String userIdHeader,
            @RequestHeader(value = AuthHelper.ROLE_HEADER, required = false) String role,
            @PathVariable Long id) {
        return service.getById(id, AuthHelper.requireUserId(userIdHeader), role);
    }

    @PostMapping("/bookings/{id}/pay")
    public BookingResponse pay(
            @RequestHeader(value = AuthHelper.USER_ID_HEADER, required = false) String userIdHeader,
            @PathVariable Long id,
            @Valid @RequestBody PayRequest request) {
        return service.pay(id, AuthHelper.requireUserId(userIdHeader), request);
    }

    @PostMapping("/bookings/{id}/cancel")
    public BookingResponse cancel(
            @RequestHeader(value = AuthHelper.USER_ID_HEADER, required = false) String userIdHeader,
            @RequestHeader(value = AuthHelper.ROLE_HEADER, required = false) String role,
            @PathVariable Long id) {
        return service.cancel(id, AuthHelper.requireUserId(userIdHeader), role);
    }

    /** ADMIN: xem tất cả đơn, lọc theo status và showtimeId. */
    @GetMapping("/bookings")
    public List<BookingResponse> listAll(
            @RequestHeader(value = AuthHelper.ROLE_HEADER, required = false) String role,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Long showtimeId) {
        AuthHelper.requireAdmin(role);
        return service.listAll(status, showtimeId);
    }
}
