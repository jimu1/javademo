package com.example.javademo.diagnosis;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The partner store is an in-memory singleton, so each test method runs against
 * a fresh context to avoid cross-test state leakage.
 */
@SpringBootTest(properties = "admin.token=test-token")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PartnerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rejectsRequestsWithoutToken() throws Exception {
        mockMvc.perform(get("/admin/partners"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/admin/partners/1/diagnose"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/admin/partners/import"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createsListsAndDiagnosesPartner() throws Exception {
        long id = createPartner("p1", "https://example.com", "[\"/bin/echo\",\"{address}\"]");

        mockMvc.perform(get("/admin/partners").header("X-Admin-Token", "test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("p1"))
                .andExpect(jsonPath("$[0].address").value("https://example.com"));

        mockMvc.perform(post("/admin/partners/{id}/diagnose", id).header("X-Admin-Token", "test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OK"))
                .andExpect(jsonPath("$.exitCode").value(0));

        mockMvc.perform(get("/admin/partners/{id}/diagnoses", id).header("X-Admin-Token", "test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("OK"));
    }

    @Test
    void rejectsInvalidPartnerOnCreate() throws Exception {
        mockMvc.perform(post("/admin/partners")
                        .header("X-Admin-Token", "test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"p1\",\"address\":\"file:///etc/passwd\",\"command\":[\"/bin/echo\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void returnsNotFoundForUnknownPartner() throws Exception {
        mockMvc.perform(get("/admin/partners/999").header("X-Admin-Token", "test-token"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/admin/partners/999/diagnose").header("X-Admin-Token", "test-token"))
                .andExpect(status().isNotFound());
    }

    @Test
    void importsLegacyConfig() throws Exception {
        mockMvc.perform(post("/admin/partners/import")
                        .header("X-Admin-Token", "test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"name\":\"Legacy\",\"url\":\"https://legacy.example.com\","
                                + "\"command\":\"/bin/echo ok\"}]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(1));

        mockMvc.perform(get("/admin/partners").header("X-Admin-Token", "test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Legacy"));
    }

    private long createPartner(String name, String address, String commandJson) throws Exception {
        String body = "{\"name\":\"" + name + "\",\"address\":\"" + address + "\",\"command\":" + commandJson + "}";
        String response = mockMvc.perform(post("/admin/partners")
                        .header("X-Admin-Token", "test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(response, "$.id");
        return id.longValue();
    }
}
