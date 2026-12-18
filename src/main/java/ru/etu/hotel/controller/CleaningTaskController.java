package ru.etu.hotel.controller;

import jakarta.validation.Valid;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.etu.hotel.dto.AssignEmployeeRequest;
import ru.etu.hotel.dto.CleaningTaskRequest;
import ru.etu.hotel.dto.CleaningTaskResponse;
import ru.etu.hotel.dto.EmployeeWorkload;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.service.CleaningScheduleService;
import ru.etu.hotel.service.UserService;

/**
 * График уборки. Если дата не указана — используется сегодняшняя.
 */
@RestController
@RequestMapping("/api/cleaning-tasks")
public class CleaningTaskController {

    private final CleaningScheduleService scheduleService;
    private final UserService userService;
    private final Clock clock;

    public CleaningTaskController(CleaningScheduleService scheduleService, UserService userService, Clock clock) {
        this.scheduleService = scheduleService;
        this.userService = userService;
        this.clock = clock;
    }

    @GetMapping
    public List<CleaningTaskResponse> schedule(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return scheduleService.getSchedule(orToday(date));
    }

    @GetMapping("/{id}")
    public CleaningTaskResponse findById(@PathVariable Long id) {
        return scheduleService.findById(id);
    }

    /** Задачи текущего пользователя (горничной), если учётная запись привязана к сотруднику. */
    @GetMapping("/my")
    public List<CleaningTaskResponse> mySchedule(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Principal principal) {
        Long employeeId = userService.findEmployeeId(principal.getName())
                .orElseThrow(() -> new BusinessRuleException("Учётная запись не привязана к сотруднику"));
        return scheduleService.getEmployeeSchedule(employeeId, orToday(date));
    }

    @GetMapping("/employee/{employeeId}")
    public List<CleaningTaskResponse> employeeSchedule(
            @PathVariable Long employeeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return scheduleService.getEmployeeSchedule(employeeId, orToday(date));
    }

    /** Нагрузка горничных на день. */
    @GetMapping("/workload")
    public List<EmployeeWorkload> workload(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return scheduleService.getWorkload(orToday(date));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CleaningTaskResponse create(@Valid @RequestBody CleaningTaskRequest request) {
        return scheduleService.create(request);
    }

    /** Автоматически сформировать график уборки на день. */
    @PostMapping("/generate")
    public List<CleaningTaskResponse> generate(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return scheduleService.generateDailySchedule(orToday(date));
    }

    @PostMapping("/{id}/assign")
    public CleaningTaskResponse assign(@PathVariable Long id, @Valid @RequestBody AssignEmployeeRequest request) {
        return scheduleService.assign(id, request.employeeId());
    }

    @PostMapping("/{id}/start")
    public CleaningTaskResponse start(@PathVariable Long id) {
        return scheduleService.start(id);
    }

    @PostMapping("/{id}/complete")
    public CleaningTaskResponse complete(@PathVariable Long id) {
        return scheduleService.complete(id);
    }

    @PostMapping("/{id}/cancel")
    public CleaningTaskResponse cancel(@PathVariable Long id) {
        return scheduleService.cancel(id);
    }

    private LocalDate orToday(LocalDate date) {
        return date != null ? date : LocalDate.now(clock);
    }
}
