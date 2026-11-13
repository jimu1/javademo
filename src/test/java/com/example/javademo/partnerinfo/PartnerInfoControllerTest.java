package com.example.javademo.partnerinfo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The registry is an in-memory singleton seeded on startup, so each test method
 * runs against a fresh context to avoid cross-test state leakage.
 */
@SpringBootTest(properties = "admin.token=test-token")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PartnerInfoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rejectsRequestsWithoutToken() throws Exception {
        mockMvc.perform(get("/admin/partner-info"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returnsSeededPartnersWithPagingMetadata() throws Exception {
        mockMvc.perform(get("/admin/partner-info").header("X-Admin-Token", "test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(5))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.items[0].code").value("P0001"))
                .andExpect(jsonPath("$.items[0].name").value("顺丰速运"))
                .andExpect(jsonPath("$.items[0].status").value("active"))
                .andExpect(jsonPath("$.items[0].createdAt").isNumber())
                // Only the allowed fields are exposed: no internal id.
                .andExpect(jsonPath("$.items[0].id").doesNotExist());
    }

    @Test
    void filtersByKeywordAndStatus() throws Exception {
        mockMvc.perform(get("/admin/partner-info")
                        .header("X-Admin-Token", "test-token")
                        .param("keyword", "顺")
                        .param("status", "active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3));

        mockMvc.perform(get("/admin/partner-info")
                        .header("X-Admin-Token", "test-token")
                        .param("status", "disabled"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[0].status").value("disabled"));
    }

    @Test
    void paginatesAndSorts() throws Exception {
        mockMvc.perform(get("/admin/partner-info")
                        .header("X-Admin-Token", "test-token")
                        .param("page", "2")
                        .param("size", "2")
                        .param("sort", "name")
                        .param("order", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(5))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.items.length()").value(2));

        mockMvc.perform(get("/admin/partner-info")
                        .header("X-Admin-Token", "test-token")
                        .param("order", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].code").value("P0005"));
    }

    @Test
    void rejectsInvalidParameters() throws Exception {
        mockMvc.perform(get("/admin/partner-info")
                        .header("X-Admin-Token", "test-token")
                        .param("status", "unknown"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        mockMvc.perform(get("/admin/partner-info")
                        .header("X-Admin-Token", "test-token")
                        .param("size", "0"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/admin/partner-info")
                        .header("X-Admin-Token", "test-token")
                        .param("sort", "bogus"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/admin/partner-info")
                        .header("X-Admin-Token", "test-token")
                        .param("size", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid request parameter"));
    }
}
