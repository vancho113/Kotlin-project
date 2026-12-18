package ru.etu.hotel.model.value;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

/**
 * Период проживания (value object): дата заезда и дата выезда.
 * <p>
 * Бронирование посуточное: ночь с {@code checkInDate} по {@code checkOutDate - 1} оплачивается,
 * в день выезда номер уже свободен для нового гостя.
 * Объект неизменяемый, корректность дат проверяется в конструкторе.
 */
@Embeddable
public class StayPeriod {

    @Column(name = "check_in_date", nullable = false)
    private LocalDate checkInDate;

    @Column(name = "check_out_date", nullable = false)
    private LocalDate checkOutDate;

    /** Нужен только JPA. */
    protected StayPeriod() {
    }

    public StayPeriod(LocalDate checkInDate, LocalDate checkOutDate) {
        if (checkInDate == null || checkOutDate == null) {
            throw new IllegalArgumentException("Даты заезда и выезда обязательны");
        }
        if (!checkOutDate.isAfter(checkInDate)) {
            throw new IllegalArgumentException("Дата выезда должна быть позже даты заезда");
        }
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
    }

    public LocalDate getCheckInDate() {
        return checkInDate;
    }

    public LocalDate getCheckOutDate() {
        return checkOutDate;
    }

    /** Количество оплачиваемых ночей. */
    public long getNights() {
        return ChronoUnit.DAYS.between(checkInDate, checkOutDate);
    }

    /** Список дат, за ночь после которых берётся плата. */
    public List<LocalDate> getNightDates() {
        return checkInDate.datesUntil(checkOutDate).toList();
    }

    /** Количество ночей с пятницы на субботу и с субботы на воскресенье. */
    public long getWeekendNights() {
        return getNightDates().stream()
                .filter(date -> date.getDayOfWeek() == DayOfWeek.FRIDAY
                        || date.getDayOfWeek() == DayOfWeek.SATURDAY)
                .count();
    }

    /** Пересекаются ли два периода (день выезда одного может совпадать с днём заезда другого). */
    public boolean overlaps(StayPeriod other) {
        return checkInDate.isBefore(other.checkOutDate) && other.checkInDate.isBefore(checkOutDate);
    }

    /** Проживает ли гость в ночь с {@code date} на следующий день. */
    public boolean coversNight(LocalDate date) {
        return !date.isBefore(checkInDate) && date.isBefore(checkOutDate);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof StayPeriod that)) {
            return false;
        }
        return Objects.equals(checkInDate, that.checkInDate) && Objects.equals(checkOutDate, that.checkOutDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(checkInDate, checkOutDate);
    }

    @Override
    public String toString() {
        return checkInDate + " — " + checkOutDate;
    }
}
