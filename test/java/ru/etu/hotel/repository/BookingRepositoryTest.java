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
import ru.etu.hotel.model.entity.Guest;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.entity.RoomCategory;
import ru.etu.hotel.model.enums.BookingStatus;
import ru.etu.hotel.model.value.StayPeriod;

/**
 * Тесты JPQL-запросов на встроенной H2 (срез JPA-слоя, без веб-части и безопасности).
 */
@DataJpaTest
class BookingRepositoryTest {

    private static final LocalDate DAY = LocalDate.of(2030, 6, 10);

    @Autowired
    private TestEntityManager em;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private RoomRepository roomRepository;

    private Room room101;
    private Room room102;
    private Guest guest;

    @BeforeEach
    void setUp() {
        RoomCategory standard = em.persist(new RoomCategory("Стандарт", null, BigDecimal.valueOf(3000), 2));
        RoomCategory family = em.persist(new RoomCategory("Семейный", null, BigDecimal.valueOf(6000), 4));
        room101 = em.persist(new Room("101", 1, standard));
        room102 = em.persist(new Room("102", 1, standard));
        em.persist(new Room("201", 2, family));
        guest = em.persist(new Guest("Иван", "Иванов", null, null, "1234 567890"));
        // room101 занят с DAY по DAY+3
        em.persist(new Booking(guest, room101, new StayPeriod(DAY, DAY.plusDays(3)), 1, BigDecimal.valueOf(9000)));
        em.flush();
    }

    @Test
    void countsOverlappingBookings() {
        long overlapping = bookingRepository.countOverlapping(room101.getId(), DAY.plusDays(2), DAY.plusDays(5),
                -1L, BookingStatus.BLOCKING);

        assertThat(overlapping).isEqualTo(1);
    }

    @Test
    void checkOutDayIsFreeForNextGuest() {
        long overlapping = bookingRepository.countOverlapping(room101.getId(), DAY.plusDays(3), DAY.plusDays(5),
                -1L, BookingStatus.BLOCKING);

        assertThat(overlapping).isZero();
    }

    @Test
    void cancelledBookingDoesNotBlockRoom() {
        Booking booking = bookingRepository.findAll().get(0);
        booking.cancel();
        em.flush();

        long overlapping = bookingRepository.countOverlapping(room101.getId(), DAY, DAY.plusDays(1),
                -1L, BookingStatus.BLOCKING);

        assertThat(overlapping).isZero();
    }

    @Test
    void findsAvailableRoomsByDatesAndCapacity() {
        List<Room> forTwo = roomRepository.findAvailable(DAY, DAY.plusDays(2), 2, BookingStatus.BLOCKING);
        List<Room> forFour = roomRepository.findAvailable(DAY, DAY.plusDays(2), 4, BookingStatus.BLOCKING);

        assertThat(forTwo).extracting(Room::getNumber).containsExactly("102", "201");
        assertThat(forFour).extracting(Room::getNumber).containsExactly("201");
    }

    @Test
    void roomUnderMaintenanceIsNotAvailable() {
        room102.startMaintenance();
        em.flush();

        List<Room> rooms = roomRepository.findAvailable(DAY, DAY.plusDays(2), 1, BookingStatus.BLOCKING);

        assertThat(rooms).extracting(Room::getNumber).containsExactly("201");
    }

    @Test
    void findsInHouseGuests() {
        Booking booking = bookingRepository.findAll().get(0);
        booking.confirm();
        booking.checkIn(DAY.atTime(14, 0));
        em.flush();

        assertThat(bookingRepository.findInHouse(DAY.plusDays(1))).hasSize(1);
        assertThat(bookingRepository.findInHouse(DAY.plusDays(3))).isEmpty();
        assertThat(bookingRepository.findDepartures(DAY.plusDays(3))).hasSize(1);
    }
}
