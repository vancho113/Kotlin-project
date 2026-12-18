package ru.etu.hotel.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import ru.etu.hotel.model.enums.CleaningType;

/**
 * Ручное создание задачи по уборке. Если {@code employeeId} не указан — горничная подбирается автоматически.
 */
public record CleaningTaskRequest(
        @NotNull Long roomId,
        @NotNull LocalDate scheduledDate,
        @NotNull CleaningType type,
        Long employeeId,
        @Size(max = 1000) String notes) {
}
