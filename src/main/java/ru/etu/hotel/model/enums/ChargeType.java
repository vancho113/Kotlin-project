package ru.etu.hotel.model.enums;

import java.math.BigDecimal;

/**
 * Способ начисления стоимости дополнительной услуги.
 * Каждая константа реализует свою формулу — пример полиморфизма через enum.
 */
public enum ChargeType {
    /** Разовая оплата (трансфер, поздний выезд). */
    ONCE {
        @Override
        public BigDecimal calculate(BigDecimal unitPrice, int quantity, long nights) {
            return unitPrice.multiply(BigDecimal.valueOf(quantity));
        }
    },
    /** Оплата за каждую ночь (завтрак, парковка). */
    PER_NIGHT {
        @Override
        public BigDecimal calculate(BigDecimal unitPrice, int quantity, long nights) {
            return unitPrice.multiply(BigDecimal.valueOf(quantity)).multiply(BigDecimal.valueOf(nights));
        }
    };

    public abstract BigDecimal calculate(BigDecimal unitPrice, int quantity, long nights);
}
