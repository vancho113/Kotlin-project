package ru.etu.hotel.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static ru.etu.hotel.TestData.MONDAY;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.etu.hotel.TestData;
import ru.etu.hotel.model.entity.CleaningTask;
import ru.etu.hotel.model.entity.Employee;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.enums.CleaningStatus;
import ru.etu.hotel.model.enums.CleaningType;
import ru.etu.hotel.repository.BookingRepository;
import ru.etu.hotel.repository.CleaningTaskRepository;
import ru.etu.hotel.repository.RoomRepository;

@ExtendWith(MockitoExtension.class)
class CleaningScheduleServiceTest {

    @Mock
    private CleaningTaskRepository taskRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private EmployeeService employeeService;

    private CleaningScheduleService service;
    private Employee ivanova;
    private Employee petrova;

    @BeforeEach
    void setUp() {
        service = new CleaningScheduleService(taskRepository, roomRepository, bookingRepository, employeeService,
                Clock.systemDefaultZone());
        ivanova = TestData.housekeeper(1L, "Иванова");
        petrova = TestData.housekeeper(2L, "Петрова");
    }

    @Test
    void assignsTaskToLeastLoadedHousekeeper() {
        // у Ивановой уже есть уборка после выезда (45 мин), у Петровой — ежедневная (20 мин)
        CleaningTask busy = new CleaningTask(TestData.room(1L, "101", 1000, 2), MONDAY, CleaningType.CHECKOUT);
        busy.assignTo(ivanova);
        CleaningTask light = new CleaningTask(TestData.room(2L, "102", 1000, 2), MONDAY, CleaningType.DAILY);
        light.assignTo(petrova);
        when(employeeService.findActiveHousekeepers()).thenReturn(List.of(ivanova, petrova));
        when(taskRepository.findByDate(MONDAY)).thenReturn(List.of(busy, light));

        CleaningTask task = new CleaningTask(TestData.room(3L, "103", 1000, 2), MONDAY, CleaningType.DAILY);
        service.autoAssign(task);

        assertThat(task.getAssignedTo()).isEqualTo(petrova);
    }

    @Test
    void leavesTaskUnassignedWhenNoHousekeepers() {
        when(employeeService.findActiveHousekeepers()).thenReturn(List.of());

        CleaningTask task = new CleaningTask(TestData.room(3L, "103", 1000, 2), MONDAY, CleaningType.DAILY);
        service.autoAssign(task);

        assertThat(task.getAssignedTo()).isNull();
    }

    @Test
    void checkoutCleaningIsCreatedOnlyOnce() {
        Room room = TestData.room(1L, "101", 1000, 2);
        when(taskRepository.existsByRoomIdAndScheduledDateAndTypeAndStatusNot(
                1L, MONDAY, CleaningType.CHECKOUT, CleaningStatus.CANCELLED)).thenReturn(true);

        Optional<CleaningTask> result = service.scheduleCheckoutCleaning(room, MONDAY);

        assertThat(result).isEmpty();
        verify(taskRepository, never()).save(any());
    }

    @Test
    void checkoutCleaningIsCreatedAndAssigned() {
        Room room = TestData.room(1L, "101", 1000, 2);
        when(taskRepository.existsByRoomIdAndScheduledDateAndTypeAndStatusNot(
                1L, MONDAY, CleaningType.CHECKOUT, CleaningStatus.CANCELLED)).thenReturn(false);
        when(employeeService.findActiveHousekeepers()).thenReturn(List.of(ivanova));
        when(taskRepository.findByDate(MONDAY)).thenReturn(List.of());
        when(taskRepository.save(any(CleaningTask.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Optional<CleaningTask> result = service.scheduleCheckoutCleaning(room, MONDAY);

        assertThat(result).isPresent();
        assertThat(result.get().getType()).isEqualTo(CleaningType.CHECKOUT);
        assertThat(result.get().getAssignedTo()).isEqualTo(ivanova);
    }
}
