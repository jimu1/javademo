package com.example.javademo.partner;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONException;
import com.alibaba.fastjson.parser.ParserConfig;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Parses a partner order payload with Fastjson and builds a normalized preview.
 *
 * <p>Security note: the partner integration pins Fastjson 1.2.60 to match the
 * partner's production environment, but that version's autoType feature is a
 * known RCE vector (CVE-2017-18349 and later bypasses). We therefore parse with
 * a dedicated {@link ParserConfig} that has autoType disabled and only ever map
 * plain, non-polymorphic DTOs, so an attacker-controlled {@code @type} is
 * rejected instead of instantiated.
 */
@Service
public class PartnerOrderPreviewService {

    private static final ParserConfig PARSER_CONFIG = new ParserConfig();

    static {
        PARSER_CONFIG.setAutoTypeSupport(false);
    }

    public OrderPreview preview(String json) {
        PartnerOrderRequest request = parse(json);
        return buildPreview(request);
    }

    private PartnerOrderRequest parse(String json) {
        try {
            return JSON.parseObject(json, PartnerOrderRequest.class, PARSER_CONFIG);
        } catch (JSONException e) {
            throw new OrderValidationException("Malformed order JSON: " + e.getMessage());
        }
    }

    private OrderPreview buildPreview(PartnerOrderRequest request) {
        String orderNo = request.getOrderNo();
        if (orderNo == null || orderNo.isBlank()) {
            throw new OrderValidationException("orderNo is required");
        }
        List<OrderItem> items = request.getItems();
        if (items == null || items.isEmpty()) {
            throw new OrderValidationException("items must not be empty");
        }

        List<PreviewItem> previewItems = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            OrderItem item = items.get(i);
            String name = item.getName() == null ? "" : item.getName();
            if (name.isBlank()) {
                throw new OrderValidationException("items[" + i + "].name is required");
            }
            BigDecimal unitPrice = item.getUnitPrice() == null ? BigDecimal.ZERO : item.getUnitPrice();
            int quantity = item.getQuantity() == null ? 0 : item.getQuantity();
            BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
            previewItems.add(new PreviewItem(item.getSku(), name, unitPrice, quantity, subtotal));
        }

        BigDecimal total = request.getTotalAmount() == null ? BigDecimal.ZERO : request.getTotalAmount();
        return new OrderPreview(orderNo, request.getCustomerName(), total, previewItems.size(), previewItems);
    }
}
