package ru.etu.hotel.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import ru.etu.hotel.model.entity.CleaningTask;
import ru.etu.hotel.model.entity.Employee;
import ru.etu.hotel.model.enums.CleaningStatus;
import ru.etu.hotel.model.enums.CleaningType;

public record CleaningTaskResponse(
        Long id,
        Long roomId,
        String roomNumber,
        int floor,
        LocalDate scheduledDate,
        CleaningType type,
        int durationMinutes,
        CleaningStatus status,
        Long employeeId,
        String employeeName,
        String notes,
        LocalDateTime startedAt,
        LocalDateTime completedAt) {

    public static CleaningTaskResponse from(CleaningTask t) {
        Employee employee = t.getAssignedTo();
        return new CleaningTaskResponse(t.getId(), t.getRoom().getId(), t.getRoom().getNumber(),
                t.getRoom().getFloor(), t.getScheduledDate(), t.getType(), t.getDurationMinutes(), t.getStatus(),
                employee == null ? null : employee.getId(),
                employee == null ? null : employee.getFullName(),
                t.getNotes(), t.getStartedAt(), t.getCompletedAt());
    }
}
