package ru.etu.hotel.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import ru.etu.hotel.model.enums.PaymentMethod;

public record PaymentRequest(@NotNull @Positive BigDecimal amount, @NotNull PaymentMethod method) {
}
