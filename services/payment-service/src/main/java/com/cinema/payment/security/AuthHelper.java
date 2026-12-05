package com.cinema.payment.security;

import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.FORBIDDEN;

public final class AuthHelper {

    private AuthHelper() {
    }

    public static void requireAdmin(String role) {
        if (!"ADMIN".equalsIgnoreCase(role)) {
            throw new ResponseStatusException(
                    FORBIDDEN,
                    "Bạn không có quyền xem danh sách giao dịch");
        }
    }
}