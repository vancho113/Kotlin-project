package ru.etu.hotel.service.pricing;

import java.math.BigDecimal;
import java.util.List;

/**
 * Результат расчёта стоимости: базовая цена, список корректировок и итог.
 */
public record PriceQuote(long nights,
                         BigDecimal pricePerNight,
                         BigDecimal baseTotal,
                         List<PriceAdjustment> adjustments,
                         BigDecimal total) {
}
