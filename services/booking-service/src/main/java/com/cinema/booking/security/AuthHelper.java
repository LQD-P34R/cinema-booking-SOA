package com.cinema.booking.security;

import com.cinema.booking.exception.ApiException;

/** Đọc danh tính từ header do API Gateway gắn xuống (api-contract.md mục 1.2). Không parse JWT. */
public final class AuthHelper {

    public static final String USER_ID_HEADER = "X-User-Id";
    public static final String ROLE_HEADER = "X-User-Role";
    public static final String ADMIN = "ADMIN";

    private AuthHelper() {
    }

    /** Trả userId, ném 401 nếu thiếu hoặc sai định dạng. */
    public static Long requireUserId(String header) {
        if (header == null || header.isBlank()) {
            throw ApiException.unauthorized("Bạn cần đăng nhập để thực hiện thao tác này");
        }
        try {
            return Long.valueOf(header.trim());
        } catch (NumberFormatException e) {
            throw ApiException.unauthorized("Thông tin người dùng không hợp lệ");
        }
    }

    public static boolean isAdmin(String role) {
        return ADMIN.equalsIgnoreCase(role);
    }

    public static void requireAdmin(String role) {
        if (!isAdmin(role)) {
            throw ApiException.forbidden("Bạn không có quyền thực hiện thao tác này");
        }
    }
}
