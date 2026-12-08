package com.example.javademo.employee;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Component;

@Component
public class EmployeeRepository {
    private final ConcurrentMap<String, EmployeeInfo> employees = new ConcurrentHashMap<>();

    public EmployeeInfo save(EmployeeRequest request) {
        if (request == null || blank(request.employeeId()) || blank(request.name()) || blank(request.department())) {
            throw new EmployeeValidationException("employeeId, name, and department are required");
        }
        String id = request.employeeId().trim();
        EmployeeInfo info = new EmployeeInfo(id, request.name().trim(), request.department().trim(),
                clean(request.email()), clean(request.phone()), null);
        employees.put(id, info);
        return info;
    }

    public EmployeeInfo find(String id) {
        EmployeeInfo employee = employees.get(id);
        if (employee == null) throw new EmployeeNotFoundException(id);
        return employee;
    }

    public EmployeeInfo update(String id, EmployeeRequest request) {
        if (request == null || blank(request.name()) || blank(request.department())) {
            throw new EmployeeValidationException("name and department are required");
        }
        String employeeId = id == null ? "" : id.trim();
        return employees.compute(employeeId, (key, employee) -> {
            if (employee == null) throw new EmployeeNotFoundException(employeeId);
            if (request.employeeId() != null && !request.employeeId().isBlank()
                    && !employeeId.equals(request.employeeId().trim())) {
                throw new EmployeeValidationException("employeeId cannot be changed");
            }
            return employee.withDetails(request.name().trim(), request.department().trim(),
                    clean(request.email()), clean(request.phone()));
        });
    }

    public EmployeeInfo setAvatar(String id, String avatarId) {
        return employees.compute(id, (key, employee) -> {
            if (employee == null) throw new EmployeeNotFoundException(id);
            return employee.withAvatar(avatarId);
        });
    }

    public List<EmployeeInfo> findByDepartment(String department) {
        String filter = department == null || department.isBlank() ? null : department.trim().toLowerCase(Locale.ROOT);
        return employees.values().stream()
                .filter(e -> filter == null || e.department().toLowerCase(Locale.ROOT).equals(filter))
                .sorted(Comparator.comparing(EmployeeInfo::employeeId))
                .toList();
    }

    private static boolean blank(String value) { return value == null || value.isBlank(); }
    private static String clean(String value) { return value == null || value.isBlank() ? "" : value.trim(); }
}
