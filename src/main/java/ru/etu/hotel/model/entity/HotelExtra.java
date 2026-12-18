package ru.etu.hotel.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import ru.etu.hotel.model.enums.ChargeType;

/**
 * Дополнительная услуга отеля: завтрак, парковка, трансфер, поздний выезд...
 */
@Entity
@Table(name = "hotel_extras")
public class HotelExtra extends BaseEntity {

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(name = "charge_type", nullable = false, length = 20)
    private ChargeType chargeType;

    @Column(nullable = false)
    private boolean active = true;

    protected HotelExtra() {
    }

    public HotelExtra(String name, String description, BigDecimal price, ChargeType chargeType) {
        this.name = name;
        this.description = description;
        this.price = requireValidPrice(price);
        this.chargeType = chargeType;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = requireValidPrice(price);
    }

    private static BigDecimal requireValidPrice(BigDecimal price) {
        if (price == null || price.signum() < 0) {
            throw new IllegalArgumentException("Цена услуги не может быть отрицательной");
        }
        return price;
    }

    public ChargeType getChargeType() {
        return chargeType;
    }

    public void setChargeType(ChargeType chargeType) {
        this.chargeType = chargeType;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
