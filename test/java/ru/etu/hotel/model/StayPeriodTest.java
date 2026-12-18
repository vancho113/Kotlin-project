package ru.etu.hotel.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.etu.hotel.TestData.MONDAY;

import org.junit.jupiter.api.Test;
import ru.etu.hotel.model.value.StayPeriod;

class StayPeriodTest {

    @Test
    void countsNights() {
        StayPeriod period = new StayPeriod(MONDAY, MONDAY.plusDays(3));

        assertThat(period.getNights()).isEqualTo(3);
        assertThat(period.getNightDates()).containsExactly(MONDAY, MONDAY.plusDays(1), MONDAY.plusDays(2));
    }

    @Test
    void rejectsCheckOutNotAfterCheckIn() {
        assertThatThrownBy(() -> new StayPeriod(MONDAY, MONDAY))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StayPeriod(MONDAY, MONDAY.minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void overlappingPeriods() {
        StayPeriod first = new StayPeriod(MONDAY, MONDAY.plusDays(3));
        StayPeriod second = new StayPeriod(MONDAY.plusDays(2), MONDAY.plusDays(5));

        assertThat(first.overlaps(second)).isTrue();
        assertThat(second.overlaps(first)).isTrue();
    }

    @Test
    void checkOutDayCanBeNextCheckInDay() {
        StayPeriod first = new StayPeriod(MONDAY, MONDAY.plusDays(3));
        StayPeriod next = new StayPeriod(MONDAY.plusDays(3), MONDAY.plusDays(4));

        assertThat(first.overlaps(next)).isFalse();
    }

    @Test
    void countsWeekendNights() {
        // понедельник → следующий понедельник: ночи с пятницы и с субботы
        StayPeriod week = new StayPeriod(MONDAY, MONDAY.plusDays(7));

        assertThat(week.getWeekendNights()).isEqualTo(2);
    }

    @Test
    void coversNightExcludesCheckOutDay() {
        StayPeriod period = new StayPeriod(MONDAY, MONDAY.plusDays(2));

        assertThat(period.coversNight(MONDAY)).isTrue();
        assertThat(period.coversNight(MONDAY.plusDays(1))).isTrue();
        assertThat(period.coversNight(MONDAY.plusDays(2))).isFalse();
    }
}
