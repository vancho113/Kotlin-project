package ru.etu.hotel.service.pricing;

import java.math.BigDecimal;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Скидка 10% при проживании от 7 ночей.
 */
@Component
@Order(2)
public class LongStayDiscountRule extends PercentagePriceRule {

    static final int MIN_NIGHTS = 7;
    static final BigDecimal DISCOUNT_PERCENT = BigDecimal.valueOf(10);

    @Override
    protected boolean isApplicable(PricingContext context) {
        return context.period().getNights() >= MIN_NIGHTS;
    }

    @Override
    protected BigDecimal percent(PricingContext context) {
        return DISCOUNT_PERCENT.negate();
    }

    @Override
    protected String describe(PricingContext context) {
        return "Скидка за длительное проживание (от " + MIN_NIGHTS + " ночей) -" + DISCOUNT_PERCENT + "%";
    }
}
