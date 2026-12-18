package ru.etu.hotel.dto;

import jakarta.validation.constraints.NotNull;

public record AssignEmployeeRequest(@NotNull Long employeeId) {
}
