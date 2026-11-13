package com.example.javademo.proxy;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"proxy.api-key=test-proxy-key", "admin.token=test-token"})
@AutoConfigureMockMvc
class ProxyApiKeyFilterTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void proxyWithoutKeyIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/proxy").param("url", "file:///etc/passwd"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void proxyWithWrongKeyIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/proxy").param("url", "file:///etc/passwd")
                        .header(ProxyApiKeyFilter.HEADER, "wrong"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void proxyWithCorrectKeyReachesValidation() throws Exception {
        // The file scheme is rejected by the proxy itself, proving the filter passed.
        mockMvc.perform(get("/api/proxy").param("url", "file:///etc/passwd")
                        .header(ProxyApiKeyFilter.HEADER, "test-proxy-key"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void otherPathsAreNotSubjectToTheFilter() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isNotFound());
    }
}
