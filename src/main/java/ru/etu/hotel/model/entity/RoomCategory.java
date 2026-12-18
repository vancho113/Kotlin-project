package ru.etu.hotel.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * Категория номера: «Стандарт», «Люкс» и т.п. Задаёт базовую цену за ночь и вместимость.
 */
@Entity
@Table(name = "room_categories")
public class RoomCategory extends BaseEntity {

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(name = "base_price_per_night", nullable = false, precision = 12, scale = 2)
    private BigDecimal basePricePerNight;

    @Column(nullable = false)
    private int capacity;

    protected RoomCategory() {
    }

    public RoomCategory(String name, String description, BigDecimal basePricePerNight, int capacity) {
        this.name = name;
        this.description = description;
        this.basePricePerNight = requireValidPrice(basePricePerNight);
        this.capacity = requireValidCapacity(capacity);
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

    public BigDecimal getBasePricePerNight() {
        return basePricePerNight;
    }

    public void setBasePricePerNight(BigDecimal basePricePerNight) {
        this.basePricePerNight = requireValidPrice(basePricePerNight);
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = requireValidCapacity(capacity);
    }

    private static BigDecimal requireValidPrice(BigDecimal price) {
        if (price == null || price.signum() <= 0) {
            throw new IllegalArgumentException("Цена за ночь должна быть положительной");
        }
        return price;
    }

    private static int requireValidCapacity(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Вместимость должна быть не меньше 1");
        }
        return capacity;
    }
}
