package ru.etu.hotel.service.pricing;

import java.math.BigDecimal;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Наценка 20% за ночи с пятницы на субботу и с субботы на воскресенье.
 */
@Component
@Order(1)
public class WeekendSurchargeRule extends PercentagePriceRule {

    static final BigDecimal SURCHARGE_PERCENT = BigDecimal.valueOf(20);

    @Override
    protected boolean isApplicable(PricingContext context) {
        return context.period().getWeekendNights() > 0;
    }

    @Override
    protected BigDecimal percent(PricingContext context) {
        return SURCHARGE_PERCENT;
    }

    @Override
    protected BigDecimal baseFor(BigDecimal subtotal, PricingContext context) {
        return context.basePricePerNight().multiply(BigDecimal.valueOf(context.period().getWeekendNights()));
    }

    @Override
    protected String describe(PricingContext context) {
        return "Наценка выходного дня +" + SURCHARGE_PERCENT + "% (ночей: "
                + context.period().getWeekendNights() + ")";
    }
}
