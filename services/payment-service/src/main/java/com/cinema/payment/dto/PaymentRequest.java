package com.cinema.payment.dto;

import com.cinema.payment.entity.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PaymentRequest {

    @NotNull(message = "Mã đơn đặt vé không được để trống")
    @Positive(message = "Mã đơn đặt vé phải lớn hơn 0")
    private Long bookingId;

    @NotNull(message = "Mã người dùng không được để trống")
    @Positive(message = "Mã người dùng phải lớn hơn 0")
    private Long userId;

    @NotNull(message = "Số tiền không được để trống")
    @Positive(message = "Số tiền phải lớn hơn 0")
    private Long amount;

    @NotNull(message = "Phương thức thanh toán không được để trống")
    private PaymentMethod method;

    @Pattern(regexp = "SUCCESS|FAILED", message = "Kết quả mô phỏng chỉ nhận SUCCESS hoặc FAILED")
    private String simulateResult;
}