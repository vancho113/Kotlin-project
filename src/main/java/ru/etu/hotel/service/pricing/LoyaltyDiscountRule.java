package ru.etu.hotel.service.pricing;

import java.math.BigDecimal;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import ru.etu.hotel.model.enums.LoyaltyLevel;

/**
 * Скидка постоянного гостя по уровню программы лояльности (SILVER — 5%, GOLD — 10%).
 */
@Component
@Order(3)
public class LoyaltyDiscountRule extends PercentagePriceRule {

    @Override
    protected boolean isApplicable(PricingContext context) {
        return context.guest() != null && context.guest().getLoyaltyLevel() != LoyaltyLevel.NONE;
    }

    @Override
    protected BigDecimal percent(PricingContext context) {
        return context.guest().getLoyaltyLevel().getDiscountPercent().negate();
    }

    @Override
    protected String describe(PricingContext context) {
        LoyaltyLevel level = context.guest().getLoyaltyLevel();
        return "Скидка программы лояльности " + level + " -" + level.getDiscountPercent() + "%";
    }
}
