package ru.etu.hotel.service.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Шаблон для правил, которые меняют цену на процент (паттерн «Шаблонный метод»).
 * Наследнику достаточно сказать, применимо ли правило, какой процент и как его назвать.
 */
public abstract class PercentagePriceRule implements PriceRule {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    @Override
    public final Optional<PriceAdjustment> apply(BigDecimal subtotal, PricingContext context) {
        if (!isApplicable(context)) {
            return Optional.empty();
        }
        BigDecimal amount = baseFor(subtotal, context)
                .multiply(percent(context))
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        return Optional.of(new PriceAdjustment(describe(context), amount));
    }

    protected abstract boolean isApplicable(PricingContext context);

    /** Процент: положительный — наценка, отрицательный — скидка. */
    protected abstract BigDecimal percent(PricingContext context);

    protected abstract String describe(PricingContext context);

    /** Сумма, от которой считается процент. По умолчанию — текущая промежуточная сумма. */
    protected BigDecimal baseFor(BigDecimal subtotal, PricingContext context) {
        return subtotal;
    }
}
