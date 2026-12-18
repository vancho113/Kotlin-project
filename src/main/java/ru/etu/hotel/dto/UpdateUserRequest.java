package ru.etu.hotel.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.etu.hotel.model.enums.Role;

/**
 * Изменение учётной записи. Если {@code password} не указан — пароль остаётся прежним.
 */
public record UpdateUserRequest(
        @NotNull Role role,
        @NotNull Boolean enabled,
        @Size(min = 6, max = 100) String password,
        Long employeeId) {
}
