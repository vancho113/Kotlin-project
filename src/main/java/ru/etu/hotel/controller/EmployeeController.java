package ru.etu.hotel.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.etu.hotel.dto.EmployeeRequest;
import ru.etu.hotel.dto.EmployeeResponse;
import ru.etu.hotel.service.EmployeeService;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController extends AbstractCrudController<EmployeeRequest, EmployeeResponse> {

    public EmployeeController(EmployeeService service) {
        super(service);
    }
}
