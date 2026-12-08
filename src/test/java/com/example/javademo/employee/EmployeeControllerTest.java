package com.example.javademo.employee;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "admin.token=test-token",
        "employee.avatar-directory=${java.io.tmpdir}/javademo-avatar-controller-test"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class EmployeeControllerTest {
    @Autowired private MockMvc mockMvc;

    private void addEmployee(String id, String department) throws Exception {
        mockMvc.perform(post("/admin/employees").header("X-Admin-Token", "test-token")
                        .contentType("application/json")
                        .content("{\"employeeId\":\"" + id + "\",\"name\":\"Name " + id
                                + "\",\"department\":\"" + department + "\",\"email\":\"a@example.com\",\"phone\":\"123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void exportsDepartmentAsXlsxAndRequiresAdminToken() throws Exception {
        addEmployee("E-1", "Engineering");
        addEmployee("E-2", "Sales");
        byte[] workbookBytes = mockMvc.perform(get("/admin/employees/export")
                        .header("X-Admin-Token", "test-token").param("department", "Engineering"))
                .andExpect(status().isOk())
                .andExpect(result -> org.junit.jupiter.api.Assertions.assertTrue(
                        result.getResponse().getContentType().contains("spreadsheetml.sheet")))
                .andReturn().getResponse().getContentAsByteArray();
        try (XSSFWorkbook workbook = new XSSFWorkbook(new java.io.ByteArrayInputStream(workbookBytes))) {
            org.junit.jupiter.api.Assertions.assertEquals(2, workbook.getSheetAt(0).getPhysicalNumberOfRows());
            org.junit.jupiter.api.Assertions.assertEquals("E-1", workbook.getSheetAt(0).getRow(1).getCell(0).getStringCellValue());
        }
        mockMvc.perform(get("/admin/employees/export")).andExpect(status().isUnauthorized());
    }

    @Test
    void uploadsAndPreviewsValidatedAvatar() throws Exception {
        addEmployee("E-3", "Engineering");
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", png);
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", png.toByteArray());
        mockMvc.perform(multipart("/admin/employees/E-3/avatar").file(file).header("X-Admin-Token", "test-token"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.avatarId").isNotEmpty());
        mockMvc.perform(get("/admin/employees/E-3/avatar").header("X-Admin-Token", "test-token"))
                .andExpect(status().isOk()).andExpect(result -> {
                    org.junit.jupiter.api.Assertions.assertEquals("image/png", result.getResponse().getContentType());
                    org.junit.jupiter.api.Assertions.assertEquals("nosniff", result.getResponse().getHeader("X-Content-Type-Options"));
                });
    }

    @Test
    void rejectsNonImageAvatar() throws Exception {
        addEmployee("E-4", "Engineering");
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", "not-an-image".getBytes());
        mockMvc.perform(multipart("/admin/employees/E-4/avatar").file(file).header("X-Admin-Token", "test-token"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updatesEmployeeDetailsWithoutChangingIdOrAvatar() throws Exception {
        addEmployee("E-5", "Engineering");
        mockMvc.perform(put("/admin/employees/E-5").header("X-Admin-Token", "test-token")
                        .contentType("application/json")
                        .content("{\"employeeId\":\"E-5\",\"name\":\"Updated\",\"department\":\"Sales\",\"email\":\"new@example.com\",\"phone\":\"456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated"))
                .andExpect(jsonPath("$.department").value("Sales"))
                .andExpect(jsonPath("$.email").value("new@example.com"));
        mockMvc.perform(put("/admin/employees/missing").header("X-Admin-Token", "test-token")
                        .contentType("application/json")
                        .content("{\"name\":\"Updated\",\"department\":\"Sales\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/admin/employees/E-5").contentType("application/json")
                        .content("{\"name\":\"Updated\",\"department\":\"Sales\"}"))
                .andExpect(status().isUnauthorized());
    }
}
