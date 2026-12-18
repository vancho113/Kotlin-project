package ru.etu.hotel.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.model.enums.BookingStatus;

/**
 * Отзыв гостя о проживании. Оставить можно только один раз и только после выезда.
 */
@Entity
@Table(name = "reviews")
public class Review extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @Column(nullable = false)
    private int rating;

    @Column(length = 2000)
    private String comment;

    protected Review() {
    }

    public Review(Booking booking, int rating, String comment) {
        if (booking.getStatus() != BookingStatus.CHECKED_OUT) {
            throw new BusinessRuleException("Отзыв можно оставить только после выезда");
        }
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Оценка должна быть от 1 до 5");
        }
        this.booking = booking;
        this.rating = rating;
        this.comment = comment;
    }

    public Booking getBooking() {
        return booking;
    }

    public int getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }
}
