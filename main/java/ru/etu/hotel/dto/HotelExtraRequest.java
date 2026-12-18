package ru.etu.hotel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import ru.etu.hotel.model.enums.ChargeType;

public record HotelExtraRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 1000) String description,
        @NotNull @PositiveOrZero BigDecimal price,
        @NotNull ChargeType chargeType,
        Boolean active) {
}
