package ru.etu.hotel.service.pricing;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Правило ценообразования (паттерн «Стратегия»).
 * <p>
 * Каждое правило получает текущую промежуточную сумму и контекст и возвращает корректировку,
 * если оно применимо. Чтобы добавить новое правило (например, сезонную наценку), достаточно
 * создать ещё один класс-реализацию с аннотацией {@code @Component} — сервис расчёта менять не нужно.
 */
public interface PriceRule {

    Optional<PriceAdjustment> apply(BigDecimal subtotal, PricingContext context);
}
