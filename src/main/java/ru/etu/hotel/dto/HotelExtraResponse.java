package ru.etu.hotel.dto;

import java.math.BigDecimal;
import ru.etu.hotel.model.entity.HotelExtra;
import ru.etu.hotel.model.enums.ChargeType;

public record HotelExtraResponse(Long id, String name, String description, BigDecimal price,
                                 ChargeType chargeType, boolean active) {

    public static HotelExtraResponse from(HotelExtra extra) {
        return new HotelExtraResponse(extra.getId(), extra.getName(), extra.getDescription(), extra.getPrice(),
                extra.getChargeType(), extra.isActive());
    }
}
