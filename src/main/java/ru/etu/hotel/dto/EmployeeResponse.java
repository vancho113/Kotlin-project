package ru.etu.hotel.dto;

import java.time.LocalDate;
import ru.etu.hotel.model.entity.Employee;
import ru.etu.hotel.model.enums.EmployeePosition;

public record EmployeeResponse(Long id, String firstName, String lastName, String fullName, String phone,
                               String email, EmployeePosition position, LocalDate hireDate, boolean active) {

    public static EmployeeResponse from(Employee e) {
        return new EmployeeResponse(e.getId(), e.getFirstName(), e.getLastName(), e.getFullName(), e.getPhone(),
                e.getEmail(), e.getPosition(), e.getHireDate(), e.isActive());
    }
}
