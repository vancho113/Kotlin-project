package ru.etu.hotel.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.etu.hotel.TestData.MONDAY;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.etu.hotel.TestData;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.model.entity.Booking;
import ru.etu.hotel.model.entity.Guest;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.enums.BookingStatus;
import ru.etu.hotel.model.enums.ChargeType;
import ru.etu.hotel.model.enums.PaymentMethod;
import ru.etu.hotel.model.enums.RoomStatus;

class BookingTest {

    private Room room;
    private Guest guest;
    private Booking booking;

    @BeforeEach
    void setUp() {
        room = TestData.room(1L, "101", 1000, 2);
        guest = TestData.guest(1L);
        booking = new Booking(guest, room, TestData.period(MONDAY, 3), 2, BigDecimal.valueOf(3000));
    }

    @Test
    void newBookingIsPending() {
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(booking.getBalance()).isEqualByComparingTo("3000");
    }

    @Test
    void rejectsMoreGuestsThanCapacity() {
        assertThatThrownBy(() -> new Booking(guest, room, TestData.period(MONDAY, 1), 3, BigDecimal.TEN))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void fullLifecycle() {
        booking.confirm();
        booking.checkIn(MONDAY.atTime(14, 0));

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CHECKED_IN);
        assertThat(room.getStatus()).isEqualTo(RoomStatus.OCCUPIED);

        booking.addPayment(BigDecimal.valueOf(3000), PaymentMethod.CARD, MONDAY.atTime(14, 5));
        booking.checkOut(MONDAY.plusDays(3).atTime(11, 0));

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CHECKED_OUT);
        assertThat(room.getStatus()).isEqualTo(RoomStatus.DIRTY);
        assertThat(guest.getCompletedStays()).isEqualTo(1);
    }

    @Test
    void cannotCheckInWithoutConfirmation() {
        assertThatThrownBy(() -> booking.checkIn(MONDAY.atTime(14, 0)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("PENDING");
        assertThat(room.getStatus()).isEqualTo(RoomStatus.AVAILABLE);
    }

    @Test
    void cannotCheckInBeforeCheckInDate() {
        booking.confirm();

        assertThatThrownBy(() -> booking.checkIn(MONDAY.minusDays(1).atTime(20, 0)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cannotCheckOutWithDebt() {
        booking.confirm();
        booking.checkIn(MONDAY.atTime(14, 0));
        booking.addPayment(BigDecimal.valueOf(1000), PaymentMethod.CASH, MONDAY.atTime(14, 5));

        assertThatThrownBy(() -> booking.checkOut(MONDAY.plusDays(3).atTime(11, 0)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("2000");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CHECKED_IN);
    }

    @Test
    void cannotOverpay() {
        assertThatThrownBy(() -> booking.addPayment(BigDecimal.valueOf(3001), PaymentMethod.CARD, MONDAY.atStartOfDay()))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void extrasAreAddedToTotal() {
        booking.addExtra(TestData.extra(1L, 500, ChargeType.PER_NIGHT), 2); // 500 * 2 * 3 ночи = 3000
        booking.addExtra(TestData.extra(2L, 1500, ChargeType.ONCE), 1);     // 1500

        assertThat(booking.getExtrasTotal()).isEqualByComparingTo("4500");
        assertThat(booking.getTotalPrice()).isEqualByComparingTo("7500");
    }

    @Test
    void cancelledBookingCannotBeChanged() {
        booking.cancel();

        assertThatThrownBy(booking::confirm).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> booking.changeStay(room, TestData.period(MONDAY, 1), 1, BigDecimal.ONE))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void paidBookingCannotBecomeCheaperThanPaidAmount() {
        booking.addPayment(BigDecimal.valueOf(3000), PaymentMethod.CARD, MONDAY.atStartOfDay());

        assertThatThrownBy(() -> booking.changeStay(room, TestData.period(MONDAY, 1), 2, BigDecimal.valueOf(1000)))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(booking.getPeriod().getNights()).isEqualTo(3);

        booking.changeStay(room, TestData.period(MONDAY, 5), 2, BigDecimal.valueOf(5000));
        assertThat(booking.getBalance()).isEqualByComparingTo("2000");
    }
}
