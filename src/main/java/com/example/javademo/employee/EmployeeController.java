package com.example.javademo.employee;

import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestPart;

@RestController
@RequestMapping("/admin/employees")
public class EmployeeController {
    private final EmployeeService employees;
    private final EmployeeAvatarService avatars;

    public EmployeeController(EmployeeService employees, EmployeeAvatarService avatars) {
        this.employees = employees;
        this.avatars = avatars;
    }

    @PostMapping
    public EmployeeInfo save(@RequestBody EmployeeRequest request) { return employees.save(request); }

    @PutMapping("/{employeeId}")
    public EmployeeInfo update(@PathVariable String employeeId, @RequestBody EmployeeRequest request) {
        return employees.update(employeeId, request);
    }

    @GetMapping
    public java.util.List<EmployeeInfo> list(@RequestParam(required = false) String department) {
        return employees.list(department);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String department) {
        String name = department == null || department.isBlank() ? "employees" : "employees-" + department.trim();
        String encoded = java.net.URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded + ".xlsx")
                .body(employees.export(department));
    }

    @PostMapping(path = "/{employeeId}/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public EmployeeInfo uploadAvatar(@PathVariable String employeeId, @RequestPart("file") MultipartFile file) {
        employees.get(employeeId);
        String avatarId = avatars.store(file);
        return employees.setAvatar(employeeId, avatarId);
    }

    @GetMapping("/{employeeId}/avatar")
    public ResponseEntity<byte[]> previewAvatar(@PathVariable String employeeId) {
        EmployeeInfo employee = employees.get(employeeId);
        if (employee.avatarId() == null) throw new EmployeeNotFoundException("avatar for " + employeeId);
        EmployeeAvatarService.Avatar avatar = avatars.load(employee.avatarId());
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(avatar.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=avatar." + avatar.extension())
                .header("X-Content-Type-Options", "nosniff")
                .body(avatar.bytes());
    }
}
