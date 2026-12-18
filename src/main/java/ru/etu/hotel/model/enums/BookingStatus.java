package ru.etu.hotel.model.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Жизненный цикл бронирования. Каждый статус знает, в какие статусы из него можно перейти
 * (простой конечный автомат).
 */
public enum BookingStatus {
    PENDING,
    CONFIRMED,
    CHECKED_IN,
    CHECKED_OUT,
    CANCELLED;

    /** Статусы, при которых номер считается занятым на даты бронирования. */
    public static final Set<BookingStatus> BLOCKING = EnumSet.of(PENDING, CONFIRMED, CHECKED_IN);

    public boolean canTransitionTo(BookingStatus target) {
        return switch (this) {
            case PENDING -> target == CONFIRMED || target == CANCELLED;
            case CONFIRMED -> target == CHECKED_IN || target == CANCELLED;
            case CHECKED_IN -> target == CHECKED_OUT;
            case CHECKED_OUT, CANCELLED -> false;
        };
    }

    /** Можно ли ещё менять даты, номер и состав бронирования. */
    public boolean isEditable() {
        return this == PENDING || this == CONFIRMED;
    }
}
