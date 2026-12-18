package ru.etu.hotel.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.etu.hotel.dto.EmployeeRequest;
import ru.etu.hotel.dto.EmployeeResponse;
import ru.etu.hotel.model.entity.Employee;
import ru.etu.hotel.model.enums.EmployeePosition;
import ru.etu.hotel.repository.EmployeeRepository;

@Service
public class EmployeeService extends AbstractCrudService<Employee, EmployeeRequest, EmployeeResponse> {

    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        super(employeeRepository, "Сотрудник");
        this.employeeRepository = employeeRepository;
    }

    /** Активные горничные — кандидаты для графика уборки. */
    @Transactional(readOnly = true)
    public List<Employee> findActiveHousekeepers() {
        return employeeRepository.findByPositionAndActiveTrueOrderById(EmployeePosition.HOUSEKEEPER);
    }

    @Override
    protected Employee createEntity(EmployeeRequest request) {
        Employee employee = new Employee(request.firstName(), request.lastName(), request.phone(), request.email(),
                request.position());
        employee.setHireDate(request.hireDate());
        if (request.active() != null) {
            employee.setActive(request.active());
        }
        return employee;
    }

    @Override
    protected void updateEntity(Employee employee, EmployeeRequest request) {
        employee.setFirstName(request.firstName());
        employee.setLastName(request.lastName());
        employee.setPhone(request.phone());
        employee.setEmail(request.email());
        employee.setPosition(request.position());
        employee.setHireDate(request.hireDate());
        if (request.active() != null) {
            employee.setActive(request.active());
        }
    }

    @Override
    protected EmployeeResponse toResponse(Employee employee) {
        return EmployeeResponse.from(employee);
    }
}
