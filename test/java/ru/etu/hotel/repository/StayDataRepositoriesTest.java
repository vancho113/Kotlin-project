package ru.etu.hotel.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import ru.etu.hotel.model.entity.Booking;
import ru.etu.hotel.model.entity.CleaningTask;
import ru.etu.hotel.model.entity.Employee;
import ru.etu.hotel.model.entity.Guest;
import ru.etu.hotel.model.entity.Review;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.entity.RoomCategory;
import ru.etu.hotel.model.enums.BookingStatus;
import ru.etu.hotel.model.enums.CleaningStatus;
import ru.etu.hotel.model.enums.CleaningType;
import ru.etu.hotel.model.enums.EmployeePosition;
import ru.etu.hotel.model.enums.PaymentMethod;
import ru.etu.hotel.model.value.StayPeriod;

/**
 * Тесты репозиториев, связанных с проживанием: оплаты, отзывы, задачи уборки.
 */
@DataJpaTest
class StayDataRepositoriesTest {

    private static final LocalDate DAY = LocalDate.of(2030, 6, 10);

    @Autowired
    private TestEntityManager em;
    @Autowired
    private PaymentRepository paymentRepository;
    @Autowired
    private ReviewRepository reviewRepository;
    @Autowired
    private CleaningTaskRepository taskRepository;
    @Autowired
    private BookingRepository bookingRepository;

    private Room room;
    private Guest guest;
    private Booking booking;

    @BeforeEach
    void setUp() {
        RoomCategory category = em.persist(new RoomCategory("Стандарт", null, BigDecimal.valueOf(3000), 2));
        room = em.persist(new Room("101", 1, category));
        guest = em.persist(new Guest("Иван", "Иванов", null, null, "1234 567890"));
        booking = new Booking(guest, room, new StayPeriod(DAY, DAY.plusDays(2)), 1, BigDecimal.valueOf(6000));
        booking.addPayment(BigDecimal.valueOf(1000), PaymentMethod.CASH, DAY.atTime(12, 0));
        booking.addPayment(BigDecimal.valueOf(5000), PaymentMethod.CARD, DAY.plusDays(1).atTime(12, 0));
        em.persistAndFlush(booking);
    }

    @Test
    void sumsPaymentsInHalfOpenInterval() {
        assertThat(paymentRepository.sumBetween(DAY.atStartOfDay(), DAY.plusDays(1).atStartOfDay()))
                .isEqualByComparingTo("1000");
        assertThat(paymentRepository.sumBetween(DAY.atStartOfDay(), DAY.plusDays(2).atStartOfDay()))
                .isEqualByComparingTo("6000");
        assertThat(paymentRepository.sumBetween(DAY.minusDays(5).atStartOfDay(), DAY.atStartOfDay()))
                .isEqualByComparingTo("0");
    }

    @Test
    void findsReviewsByRoomAndAverageRating() {
        assertThat(reviewRepository.findAverageRating()).isNull();
        booking.confirm();
        booking.checkIn(DAY.atTime(14, 0));
        booking.checkOut(DAY.plusDays(2).atTime(11, 0));
        em.persistAndFlush(new Review(booking, 4, "Хорошо"));

        assertThat(reviewRepository.existsByBookingId(booking.getId())).isTrue();
        assertThat(reviewRepository.findByBookingRoomIdOrderByCreatedAtDesc(room.getId())).hasSize(1);
        assertThat(reviewRepository.findAverageRating()).isEqualTo(4.0);
    }

    @Test
    void findsCleaningTasksByDateAndEmployee() {
        Employee maid = em.persist(new Employee("Мария", "Иванова", null, null, EmployeePosition.HOUSEKEEPER));
        CleaningTask assigned = new CleaningTask(room, DAY, CleaningType.DAILY);
        assigned.assignTo(maid);
        em.persist(assigned);
        em.persist(new CleaningTask(room, DAY.plusDays(1), CleaningType.DEEP));
        em.flush();

        assertThat(taskRepository.findByDate(DAY)).containsExactly(assigned);
        assertThat(taskRepository.findByEmployeeAndDate(maid.getId(), DAY)).containsExactly(assigned);
        assertThat(taskRepository.findByEmployeeAndDate(maid.getId(), DAY.plusDays(1))).isEmpty();
        assertThat(taskRepository.countByScheduledDateAndStatusIn(DAY, List.of(CleaningStatus.SCHEDULED)))
                .isEqualTo(1);
    }

    @Test
    void filtersBookingsByGuestAndStatus() {
        assertThat(bookingRepository.findByGuestIdAndStatusOrderByPeriodCheckInDateDesc(
                guest.getId(), BookingStatus.PENDING)).containsExactly(booking);
        assertThat(bookingRepository.findByGuestIdAndStatusOrderByPeriodCheckInDateDesc(
                guest.getId(), BookingStatus.CONFIRMED)).isEmpty();
    }
}
