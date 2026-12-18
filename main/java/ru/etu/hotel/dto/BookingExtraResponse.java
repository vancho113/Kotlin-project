package ru.etu.hotel.dto;

import java.math.BigDecimal;
import ru.etu.hotel.model.entity.BookingExtra;
import ru.etu.hotel.model.enums.ChargeType;

public record BookingExtraResponse(Long id, Long extraId, String name, ChargeType chargeType,
                                   BigDecimal unitPrice, int quantity, BigDecimal total) {

    public static BookingExtraResponse from(BookingExtra item) {
        return new BookingExtraResponse(item.getId(), item.getExtra().getId(), item.getExtra().getName(),
                item.getExtra().getChargeType(), item.getUnitPrice(), item.getQuantity(), item.getTotal());
    }
}
