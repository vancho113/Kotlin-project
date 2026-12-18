package ru.etu.hotel.dto;

/**
 * Нагрузка горничной на день: количество задач и суммарное время по нормативу.
 */
public record EmployeeWorkload(Long employeeId, String employeeName, int tasks, int totalMinutes) {
}
