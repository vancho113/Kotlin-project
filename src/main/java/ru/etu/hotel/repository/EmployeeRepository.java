package ru.etu.hotel.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.etu.hotel.model.entity.Employee;
import ru.etu.hotel.model.enums.EmployeePosition;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    List<Employee> findByPositionAndActiveTrueOrderById(EmployeePosition position);
}
