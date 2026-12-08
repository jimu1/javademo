package com.example.javademo.employee;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class EmployeeService {
    private final EmployeeRepository repository;

    public EmployeeService(EmployeeRepository repository) { this.repository = repository; }

    public EmployeeInfo save(EmployeeRequest request) { return repository.save(request); }
    public EmployeeInfo update(String id, EmployeeRequest request) { return repository.update(id, request); }
    public EmployeeInfo get(String id) { return repository.find(id); }
    public List<EmployeeInfo> list(String department) { return repository.findByDepartment(department); }
    public EmployeeInfo setAvatar(String id, String avatarId) { return repository.setAvatar(id, avatarId); }

    public byte[] export(String department) {
        List<EmployeeInfo> employees = repository.findByDepartment(department);
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Employees");
            var header = sheet.createRow(0);
            String[] columns = {"Employee ID", "Name", "Department", "Email", "Phone"};
            for (int i = 0; i < columns.length; i++) header.createCell(i).setCellValue(columns[i]);
            int rowNum = 1;
            for (EmployeeInfo employee : employees) {
                var row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(employee.employeeId());
                row.createCell(1).setCellValue(employee.name());
                row.createCell(2).setCellValue(employee.department());
                row.createCell(3).setCellValue(employee.email());
                row.createCell(4).setCellValue(employee.phone());
            }
            for (int i = 0; i < columns.length; i++) sheet.setColumnWidth(i, 22 * 256);
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Unable to generate employee workbook", e);
        }
    }
}
