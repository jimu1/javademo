package com.example.javademo.admin;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "admin.token=test-token")
@AutoConfigureMockMvc
class AdminAuthFilterTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/admin/health"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void healthWithWrongTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/admin/health").header("X-Admin-Token", "wrong"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void healthWithCorrectTokenSucceeds() throws Exception {
        mockMvc.perform(get("/admin/health").header("X-Admin-Token", "test-token"))
                .andExpect(status().isOk());
    }

    @Test
    void nonAdminPathIsNotSubjectToTheFilter() throws Exception {
        // No mapping for "/" but the token filter must not turn it into a 401.
        mockMvc.perform(get("/"))
                .andExpect(status().isNotFound());
    }
}
