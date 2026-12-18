package ru.etu.hotel.service.pricing;

import java.math.BigDecimal;

/**
 * Строка расчёта: название правила и сумма (положительная — наценка, отрицательная — скидка).
 */
public record PriceAdjustment(String description, BigDecimal amount) {
}
