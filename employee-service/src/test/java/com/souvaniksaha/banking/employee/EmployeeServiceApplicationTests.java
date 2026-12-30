package com.souvaniksaha.banking.employee;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class EmployeeServiceApplicationTests {
    @Autowired
    EmployeeRepository employees;

    @Test
    void initializesEmployees() {
        assertEquals(3, employees.count());
    }
}
