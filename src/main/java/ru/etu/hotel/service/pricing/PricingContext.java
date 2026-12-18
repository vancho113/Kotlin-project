package ru.etu.hotel.service.pricing;

import java.math.BigDecimal;
import ru.etu.hotel.model.entity.Guest;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.value.StayPeriod;

/**
 * Входные данные для расчёта стоимости проживания.
 */
public record PricingContext(Room room, Guest guest, StayPeriod period) {

    public BigDecimal basePricePerNight() {
        return room.getCategory().getBasePricePerNight();
    }

    public BigDecimal baseTotal() {
        return basePricePerNight().multiply(BigDecimal.valueOf(period.getNights()));
    }
}
