package ru.etu.hotel.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.etu.hotel.TestData;
import ru.etu.hotel.dto.EmployeeRequest;
import ru.etu.hotel.dto.EmployeeResponse;
import ru.etu.hotel.dto.HotelExtraRequest;
import ru.etu.hotel.dto.HotelExtraResponse;
import ru.etu.hotel.dto.RoomCategoryRequest;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.model.entity.Employee;
import ru.etu.hotel.model.entity.HotelExtra;
import ru.etu.hotel.model.enums.ChargeType;
import ru.etu.hotel.model.enums.EmployeePosition;
import ru.etu.hotel.repository.EmployeeRepository;
import ru.etu.hotel.repository.HotelExtraRepository;
import ru.etu.hotel.repository.RoomCategoryRepository;
import ru.etu.hotel.repository.RoomRepository;

/**
 * Unit-тесты справочников: категории номеров, дополнительные услуги, сотрудники.
 */
@ExtendWith(MockitoExtension.class)
class CatalogServicesTest {

    @Mock
    private RoomCategoryRepository categoryRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private HotelExtraRepository extraRepository;
    @Mock
    private EmployeeRepository employeeRepository;

    private RoomCategoryService categoryService;
    private HotelExtraService extraService;
    private EmployeeService employeeService;

    @BeforeEach
    void setUp() {
        categoryService = new RoomCategoryService(categoryRepository, roomRepository);
        extraService = new HotelExtraService(extraRepository);
        employeeService = new EmployeeService(employeeRepository);
    }

    @Test
    void categoryNameMustBeUnique() {
        when(categoryRepository.existsByName("Люкс")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(new RoomCategoryRequest("Люкс", null, BigDecimal.TEN, 2)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void categoryWithRoomsCannotBeDeleted() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(TestData.category(3000, 2)));
        when(roomRepository.existsByCategoryId(1L)).thenReturn(true);

        assertThatThrownBy(() -> categoryService.delete(1L)).isInstanceOf(BusinessRuleException.class);
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void extraIsActiveByDefault() {
        when(extraRepository.save(any(HotelExtra.class))).thenAnswer(invocation -> invocation.getArgument(0));

        HotelExtraResponse response = extraService.create(
                new HotelExtraRequest("Прачечная", null, BigDecimal.valueOf(700), ChargeType.ONCE, null));

        assertThat(response.active()).isTrue();
        assertThat(response.price()).isEqualByComparingTo("700");
    }

    @Test
    void extraCanBeDisabled() {
        HotelExtra extra = TestData.extra(1L, 500, ChargeType.PER_NIGHT);
        when(extraRepository.findById(1L)).thenReturn(Optional.of(extra));
        when(extraRepository.save(extra)).thenReturn(extra);

        HotelExtraResponse response = extraService.update(1L,
                new HotelExtraRequest(extra.getName(), null, BigDecimal.valueOf(600), ChargeType.PER_NIGHT, false));

        assertThat(response.active()).isFalse();
        assertThat(response.price()).isEqualByComparingTo("600");
    }

    @Test
    void dismissedHousekeeperCannotClean() {
        Employee maid = TestData.housekeeper(1L, "Иванова");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(maid));
        when(employeeRepository.save(maid)).thenReturn(maid);

        EmployeeResponse response = employeeService.update(1L, new EmployeeRequest("Мария", "Иванова", null, null,
                EmployeePosition.HOUSEKEEPER, null, false));

        assertThat(response.active()).isFalse();
        assertThat(maid.canClean()).isFalse();
    }
}
