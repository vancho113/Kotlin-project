package ru.etu.hotel.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import ru.etu.hotel.model.value.StayPeriod;

/**
 * Дополнительная услуга, добавленная к конкретному бронированию.
 * Цена фиксируется в момент добавления, чтобы изменение прайса не меняло старые счета.
 */
@Entity
@Table(name = "booking_extras")
public class BookingExtra extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "extra_id", nullable = false)
    private HotelExtra extra;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    protected BookingExtra() {
    }

    BookingExtra(Booking booking, HotelExtra extra, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Количество должно быть не меньше 1");
        }
        this.booking = booking;
        this.extra = extra;
        this.quantity = quantity;
        this.unitPrice = extra.getPrice();
    }

    /** Итоговая стоимость с учётом способа начисления (разово / за каждую ночь). */
    public BigDecimal getTotal() {
        return getTotalFor(booking.getPeriod());
    }

    /** Стоимость услуги, если бы проживание длилось указанный период. */
    BigDecimal getTotalFor(StayPeriod period) {
        return extra.getChargeType().calculate(unitPrice, quantity, period.getNights());
    }

    public Booking getBooking() {
        return booking;
    }

    public HotelExtra getExtra() {
        return extra;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }
}
