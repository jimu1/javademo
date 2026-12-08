package com.example.javademo.employee;

public class EmployeeNotFoundException extends RuntimeException {
    public EmployeeNotFoundException(String employeeId) {
        super("Employee not found: " + employeeId);
    }
}
