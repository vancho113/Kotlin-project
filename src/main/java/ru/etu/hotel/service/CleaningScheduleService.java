package ru.etu.hotel.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.etu.hotel.dto.CleaningTaskRequest;
import ru.etu.hotel.dto.CleaningTaskResponse;
import ru.etu.hotel.dto.EmployeeWorkload;
import ru.etu.hotel.exception.NotFoundException;
import ru.etu.hotel.model.entity.Booking;
import ru.etu.hotel.model.entity.CleaningTask;
import ru.etu.hotel.model.entity.Employee;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.enums.CleaningStatus;
import ru.etu.hotel.model.enums.CleaningType;
import ru.etu.hotel.model.enums.RoomStatus;
import ru.etu.hotel.repository.BookingRepository;
import ru.etu.hotel.repository.CleaningTaskRepository;
import ru.etu.hotel.repository.RoomRepository;

/**
 * График уборки номеров.
 * <ul>
 *     <li>после выезда гостя автоматически создаётся уборка типа CHECKOUT;</li>
 *     <li>{@link #generateDailySchedule} создаёт ежедневные уборки для занятых номеров
 *     и уборки для всех «грязных» номеров;</li>
 *     <li>задачи автоматически распределяются между горничными так, чтобы суммарное время
 *     по нормативу было как можно более равномерным.</li>
 * </ul>
 */
@Service
public class CleaningScheduleService {

    private final CleaningTaskRepository taskRepository;
    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final EmployeeService employeeService;
    private final Clock clock;

    public CleaningScheduleService(CleaningTaskRepository taskRepository, RoomRepository roomRepository,
                                   BookingRepository bookingRepository, EmployeeService employeeService,
                                   Clock clock) {
        this.taskRepository = taskRepository;
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
        this.employeeService = employeeService;
        this.clock = clock;
    }

    // ----------------------------------------------------------------- чтение

    @Transactional(readOnly = true)
    public List<CleaningTaskResponse> getSchedule(LocalDate date) {
        return taskRepository.findByDate(date).stream().map(CleaningTaskResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CleaningTaskResponse> getEmployeeSchedule(Long employeeId, LocalDate date) {
        return taskRepository.findByEmployeeAndDate(employeeId, date).stream()
                .map(CleaningTaskResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CleaningTaskResponse findById(Long id) {
        return CleaningTaskResponse.from(getEntity(id));
    }

    @Transactional(readOnly = true)
    public List<EmployeeWorkload> getWorkload(LocalDate date) {
        List<CleaningTask> tasks = taskRepository.findByDate(date);
        return employeeService.findActiveHousekeepers().stream()
                .map(employee -> {
                    List<CleaningTask> own = tasks.stream()
                            .filter(t -> t.getStatus() != CleaningStatus.CANCELLED)
                            .filter(t -> employee.equals(t.getAssignedTo()))
                            .toList();
                    int minutes = own.stream().mapToInt(CleaningTask::getDurationMinutes).sum();
                    return new EmployeeWorkload(employee.getId(), employee.getFullName(), own.size(), minutes);
                })
                .toList();
    }

    // ----------------------------------------------------------------- создание

    @Transactional
    public CleaningTaskResponse create(CleaningTaskRequest request) {
        Room room = roomRepository.findById(request.roomId())
                .orElseThrow(() -> new NotFoundException("Номер", request.roomId()));
        CleaningTask task = new CleaningTask(room, request.scheduledDate(), request.type());
        task.setNotes(request.notes());
        if (request.employeeId() != null) {
            task.assignTo(employeeService.getEntity(request.employeeId()));
        } else {
            autoAssign(task);
        }
        return CleaningTaskResponse.from(taskRepository.save(task));
    }

    /** Вызывается при выезде гостя. Повторно задача на тот же день не создаётся. */
    @Transactional
    public Optional<CleaningTask> scheduleCheckoutCleaning(Room room, LocalDate date) {
        if (hasTask(room, date, CleaningType.CHECKOUT)) {
            return Optional.empty();
        }
        CleaningTask task = new CleaningTask(room, date, CleaningType.CHECKOUT);
        task.setNotes("Создано автоматически после выезда гостя");
        autoAssign(task);
        return Optional.of(taskRepository.save(task));
    }

    /**
     * Формирует график уборки на день:
     * ежедневная уборка всех номеров с проживающими гостями и уборка всех «грязных» номеров.
     */
    @Transactional
    public List<CleaningTaskResponse> generateDailySchedule(LocalDate date) {
        for (Booking booking : bookingRepository.findInHouse(date)) {
            Room room = booking.getRoom();
            // в день заезда номер только что убран — ежедневная уборка не нужна
            if (!booking.getPeriod().getCheckInDate().equals(date) && !hasTask(room, date, CleaningType.DAILY)) {
                saveWithAutoAssign(new CleaningTask(room, date, CleaningType.DAILY));
            }
        }
        for (Room room : roomRepository.findByStatusOrderByNumber(RoomStatus.DIRTY)) {
            if (!hasTask(room, date, CleaningType.CHECKOUT)) {
                saveWithAutoAssign(new CleaningTask(room, date, CleaningType.CHECKOUT));
            }
        }
        return getSchedule(date);
    }

    // ----------------------------------------------------------------- действия

    @Transactional
    public CleaningTaskResponse assign(Long taskId, Long employeeId) {
        CleaningTask task = getEntity(taskId);
        task.assignTo(employeeService.getEntity(employeeId));
        return CleaningTaskResponse.from(task);
    }

    @Transactional
    public CleaningTaskResponse start(Long taskId) {
        CleaningTask task = getEntity(taskId);
        task.start(LocalDateTime.now(clock));
        return CleaningTaskResponse.from(task);
    }

    @Transactional
    public CleaningTaskResponse complete(Long taskId) {
        CleaningTask task = getEntity(taskId);
        task.complete(LocalDateTime.now(clock));
        return CleaningTaskResponse.from(task);
    }

    @Transactional
    public CleaningTaskResponse cancel(Long taskId) {
        CleaningTask task = getEntity(taskId);
        task.cancel();
        return CleaningTaskResponse.from(task);
    }

    // ----------------------------------------------------------------- вспомогательное

    private CleaningTask getEntity(Long id) {
        return taskRepository.findById(id).orElseThrow(() -> new NotFoundException("Задача уборки", id));
    }

    private boolean hasTask(Room room, LocalDate date, CleaningType type) {
        return taskRepository.existsByRoomIdAndScheduledDateAndTypeAndStatusNot(
                room.getId(), date, type, CleaningStatus.CANCELLED);
    }

    private void saveWithAutoAssign(CleaningTask task) {
        autoAssign(task);
        // сохраняем сразу, чтобы следующая задача учитывала нагрузку от этой
        taskRepository.saveAndFlush(task);
    }

    /**
     * Назначает задачу горничной с минимальной суммарной нагрузкой (в минутах) на эту дату.
     * Если горничных нет — задача остаётся без исполнителя.
     */
    void autoAssign(CleaningTask task) {
        List<Employee> housekeepers = employeeService.findActiveHousekeepers();
        if (housekeepers.isEmpty()) {
            return;
        }
        Map<Employee, Integer> load = new HashMap<>();
        housekeepers.forEach(e -> load.put(e, 0));
        for (CleaningTask existing : taskRepository.findByDate(task.getScheduledDate())) {
            Employee assignee = existing.getAssignedTo();
            if (assignee != null && existing.getStatus() != CleaningStatus.CANCELLED && load.containsKey(assignee)) {
                load.merge(assignee, existing.getDurationMinutes(), Integer::sum);
            }
        }
        housekeepers.stream()
                .min(Comparator.comparingInt((Employee e) -> load.get(e)).thenComparing(Employee::getId))
                .ifPresent(task::assignTo);
    }
}
