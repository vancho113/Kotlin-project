package ru.etu.hotel.service.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Расчёт стоимости проживания. Последовательно применяет все зарегистрированные правила
 * ({@link PriceRule}) в порядке {@code @Order}. Spring сам внедряет список всех реализаций.
 */
@Service
public class PricingService {

    private final List<PriceRule> rules;

    public PricingService(List<PriceRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public PriceQuote quote(PricingContext context) {
        BigDecimal subtotal = context.baseTotal();
        List<PriceAdjustment> adjustments = new ArrayList<>();
        for (PriceRule rule : rules) {
            var adjustment = rule.apply(subtotal, context);
            if (adjustment.isPresent()) {
                adjustments.add(adjustment.get());
                subtotal = subtotal.add(adjustment.get().amount());
            }
        }
        BigDecimal total = subtotal.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        return new PriceQuote(context.period().getNights(), context.basePricePerNight(),
                context.baseTotal(), List.copyOf(adjustments), total);
    }
}
