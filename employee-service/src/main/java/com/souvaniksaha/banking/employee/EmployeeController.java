package com.souvaniksaha.banking.employee;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/employees")
class EmployeeController {
    private final EmployeeRepository employees;

    EmployeeController(EmployeeRepository employees) {
        this.employees = employees;
    }

    record EmployeeResponse(Long id, String name, String department) {
    }

    @GetMapping
    List<EmployeeResponse> getAll() {
        return employees.findAll().stream().map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    EmployeeResponse getById(@PathVariable Long id) {
        return employees.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Employee not found with ID: " + id));
    }

    private EmployeeResponse toResponse(Employee employee) {
        return new EmployeeResponse(employee.getId(), employee.getName(), employee.getDepartment());
    }
}
