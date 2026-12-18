package ru.etu.hotel.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import ru.etu.hotel.model.entity.Payment;
import ru.etu.hotel.model.enums.PaymentMethod;

public record PaymentResponse(Long id, BigDecimal amount, PaymentMethod method, LocalDateTime paidAt) {

    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getAmount(), payment.getMethod(), payment.getPaidAt());
    }
}
