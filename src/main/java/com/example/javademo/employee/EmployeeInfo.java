package com.example.javademo.employee;

public record EmployeeInfo(String employeeId, String name, String department, String email, String phone,
                           String avatarId) {
    EmployeeInfo withAvatar(String id) {
        return new EmployeeInfo(employeeId, name, department, email, phone, id);
    }

    EmployeeInfo withDetails(String name, String department, String email, String phone) {
        return new EmployeeInfo(employeeId, name, department, email, phone, avatarId);
    }
}
