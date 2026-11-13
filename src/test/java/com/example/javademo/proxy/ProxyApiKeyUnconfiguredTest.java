package com.example.javademo.proxy;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"proxy.api-key=", "admin.token=test-token"})
@AutoConfigureMockMvc
class ProxyApiKeyUnconfiguredTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void proxyFailsClosedWhenNoKeyIsConfigured() throws Exception {
        mockMvc.perform(get("/api/proxy").param("url", "https://example.com/image.png"))
                .andExpect(status().isServiceUnavailable());
    }
}
