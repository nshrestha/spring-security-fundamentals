package com.souvaniksaha.banking.employee;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class EmployeeDataInitializer {
    @Bean
    CommandLineRunner initializeEmployees(EmployeeRepository employees) {
        return args -> {
            if (employees.count() == 0) {
                employees.save(new Employee("Rahul", "Engineering"));
                employees.save(new Employee("Priya", "Finance"));
                employees.save(new Employee("Amit", "Operations"));
            }
        };
    }
}
