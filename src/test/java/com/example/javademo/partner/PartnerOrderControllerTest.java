package com.example.javademo.partner;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class PartnerOrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void previewReturnsNormalizedOrder() throws Exception {
        mockMvc.perform(post("/partner/orders/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\":\"P-2026-0001\",\"customerName\":\"Acme Corp\","
                                + "\"totalAmount\":125.5,"
                                + "\"items\":[{\"sku\":\"A-1\",\"name\":\"Widget\",\"unitPrice\":25.1,\"quantity\":5}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderNo").value("P-2026-0001"))
                .andExpect(jsonPath("$.customerName").value("Acme Corp"))
                .andExpect(jsonPath("$.totalAmount").value(125.5))
                .andExpect(jsonPath("$.itemCount").value(1))
                .andExpect(jsonPath("$.items[0].sku").value("A-1"))
                .andExpect(jsonPath("$.items[0].name").value("Widget"))
                .andExpect(jsonPath("$.items[0].quantity").value(5))
                .andExpect(jsonPath("$.items[0].subtotal").value(125.5));
    }

    @Test
    void previewComputesSubtotalsForMultipleItems() throws Exception {
        mockMvc.perform(post("/partner/orders/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\":\"P-2026-0002\","
                                + "\"items\":[{\"name\":\"A\",\"unitPrice\":2,\"quantity\":3},"
                                + "{\"name\":\"B\",\"unitPrice\":10,\"quantity\":1}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemCount").value(2))
                .andExpect(jsonPath("$.items[0].subtotal").value(6))
                .andExpect(jsonPath("$.items[1].subtotal").value(10));
    }

    @Test
    void previewRejectsMissingOrderNo() throws Exception {
        mockMvc.perform(post("/partner/orders/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"Acme\",\"items\":[{\"name\":\"Widget\"}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("orderNo is required"));
    }

    @Test
    void previewRejectsBlankOrderNo() throws Exception {
        mockMvc.perform(post("/partner/orders/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\":\"  \",\"items\":[{\"name\":\"Widget\"}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("orderNo is required"));
    }

    @Test
    void previewRejectsMissingItems() throws Exception {
        mockMvc.perform(post("/partner/orders/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\":\"P-2026-0001\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("items must not be empty"));
    }

    @Test
    void previewRejectsEmptyItems() throws Exception {
        mockMvc.perform(post("/partner/orders/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\":\"P-2026-0001\",\"items\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("items must not be empty"));
    }

    @Test
    void previewRejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/partner/orders/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }
}
