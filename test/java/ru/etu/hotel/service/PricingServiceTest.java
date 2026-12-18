package ru.etu.hotel.service;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.etu.hotel.TestData.MONDAY;

import java.util.List;
import org.junit.jupiter.api.Test;
import ru.etu.hotel.TestData;
import ru.etu.hotel.model.entity.Guest;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.service.pricing.LongStayDiscountRule;
import ru.etu.hotel.service.pricing.LoyaltyDiscountRule;
import ru.etu.hotel.service.pricing.PriceQuote;
import ru.etu.hotel.service.pricing.PricingContext;
import ru.etu.hotel.service.pricing.PricingService;
import ru.etu.hotel.service.pricing.WeekendSurchargeRule;

/**
 * Unit-тесты расчёта стоимости: правила создаются вручную, без Spring.
 */
class PricingServiceTest {

    private final PricingService pricingService = new PricingService(List.of(
            new WeekendSurchargeRule(), new LongStayDiscountRule(), new LoyaltyDiscountRule()));

    private final Room room = TestData.room(1L, "101", 1000, 2);

    @Test
    void weekdayStayWithoutAdjustments() {
        PriceQuote quote = pricingService.quote(new PricingContext(room, TestData.guest(1L),
                TestData.period(MONDAY, 3)));

        assertThat(quote.nights()).isEqualTo(3);
        assertThat(quote.adjustments()).isEmpty();
        assertThat(quote.total()).isEqualByComparingTo("3000");
    }

    @Test
    void weekendNightsAreMoreExpensive() {
        // пятница → воскресенье: 2 ночи выходного дня, +20% к каждой
        PriceQuote quote = pricingService.quote(new PricingContext(room, null,
                TestData.period(MONDAY.plusDays(4), 2)));

        assertThat(quote.adjustments()).hasSize(1);
        assertThat(quote.total()).isEqualByComparingTo("2400");
    }

    @Test
    void longStayDiscountAppliedAfterWeekendSurcharge() {
        // 7 ночей: 7000 + 400 (две ночи выходного дня) = 7400, скидка 10% → 6660
        PriceQuote quote = pricingService.quote(new PricingContext(room, TestData.guest(1L),
                TestData.period(MONDAY, 7)));

        assertThat(quote.adjustments()).hasSize(2);
        assertThat(quote.total()).isEqualByComparingTo("6660");
    }

    @Test
    void goldGuestGetsLoyaltyDiscount() {
        Guest gold = TestData.guest(2L);
        for (int i = 0; i < 10; i++) {
            gold.registerCompletedStay();
        }

        PriceQuote quote = pricingService.quote(new PricingContext(room, gold, TestData.period(MONDAY, 3)));

        assertThat(quote.total()).isEqualByComparingTo("2700");
        assertThat(quote.adjustments().get(0).description()).contains("GOLD");
    }
}
