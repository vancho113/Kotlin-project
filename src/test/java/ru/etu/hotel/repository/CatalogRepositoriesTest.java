package ru.etu.hotel.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import ru.etu.hotel.model.entity.AppUser;
import ru.etu.hotel.model.entity.Employee;
import ru.etu.hotel.model.entity.HotelExtra;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.entity.RoomCategory;
import ru.etu.hotel.model.enums.ChargeType;
import ru.etu.hotel.model.enums.EmployeePosition;
import ru.etu.hotel.model.enums.Role;
import ru.etu.hotel.model.enums.RoomStatus;

/**
 * Тесты репозиториев справочников: номера, категории, услуги, сотрудники, пользователи.
 */
@DataJpaTest
class CatalogRepositoriesTest {

    @Autowired
    private RoomCategoryRepository categoryRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private HotelExtraRepository extraRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private AppUserRepository userRepository;

    @Test
    void findsRoomsByNumberStatusAndCategory() {
        RoomCategory category = categoryRepository.save(new RoomCategory("Люкс", null, BigDecimal.TEN, 2));
        Room dirty = new Room("301", 3, category);
        dirty.release();
        roomRepository.save(dirty);
        roomRepository.save(new Room("302", 3, category));

        assertThat(roomRepository.findByNumber("302")).isPresent();
        assertThat(roomRepository.findByStatusOrderByNumber(RoomStatus.DIRTY)).containsExactly(dirty);
        assertThat(roomRepository.countByStatus(RoomStatus.AVAILABLE)).isEqualTo(1);
        assertThat(roomRepository.existsByCategoryId(category.getId())).isTrue();
        assertThat(categoryRepository.existsByName("Люкс")).isTrue();
    }

    @Test
    void findsOnlyActiveExtrasSortedByName() {
        HotelExtra disabled = new HotelExtra("Бассейн", null, BigDecimal.TEN, ChargeType.ONCE);
        disabled.setActive(false);
        extraRepository.saveAll(List.of(disabled,
                new HotelExtra("Парковка", null, BigDecimal.TEN, ChargeType.PER_NIGHT),
                new HotelExtra("Завтрак", null, BigDecimal.TEN, ChargeType.PER_NIGHT)));

        assertThat(extraRepository.findByActiveTrueOrderByName())
                .extracting(HotelExtra::getName)
                .containsExactly("Завтрак", "Парковка");
    }

    @Test
    void findsOnlyActiveHousekeepers() {
        Employee dismissed = new Employee("Анна", "Петрова", null, null, EmployeePosition.HOUSEKEEPER);
        dismissed.setActive(false);
        Employee maid = new Employee("Мария", "Иванова", null, null, EmployeePosition.HOUSEKEEPER);
        employeeRepository.saveAll(List.of(dismissed, maid,
                new Employee("Игорь", "Кузнецов", null, null, EmployeePosition.TECHNICIAN)));

        assertThat(employeeRepository.findByPositionAndActiveTrueOrderById(EmployeePosition.HOUSEKEEPER))
                .containsExactly(maid);
    }

    @Test
    void findsUserByUsername() {
        userRepository.save(new AppUser("admin", "hash", Role.ADMIN));

        assertThat(userRepository.findByUsername("admin")).isPresent();
        assertThat(userRepository.findByUsername("ghost")).isEmpty();
        assertThat(userRepository.existsByUsername("admin")).isTrue();
    }
}
