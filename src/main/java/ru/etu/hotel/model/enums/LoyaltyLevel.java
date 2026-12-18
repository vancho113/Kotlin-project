package ru.etu.hotel.model.enums;

import java.math.BigDecimal;

/**
 * Уровень программы лояльности гостя. Определяется количеством завершённых проживаний.
 */
public enum LoyaltyLevel {
    NONE(0, 0),
    SILVER(3, 5),
    GOLD(10, 10);

    private final int minStays;
    private final int discountPercent;

    LoyaltyLevel(int minStays, int discountPercent) {
        this.minStays = minStays;
        this.discountPercent = discountPercent;
    }

    public static LoyaltyLevel forStays(int completedStays) {
        LoyaltyLevel result = NONE;
        for (LoyaltyLevel level : values()) {
            if (completedStays >= level.minStays) {
                result = level;
            }
        }
        return result;
    }

    public int getMinStays() {
        return minStays;
    }

    public BigDecimal getDiscountPercent() {
        return BigDecimal.valueOf(discountPercent);
    }
}
