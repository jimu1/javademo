package com.example.javademo.partner;

import java.math.BigDecimal;
import java.util.List;

/** The organized order preview returned to the caller. */
public record OrderPreview(String orderNo, String customerName, BigDecimal totalAmount, int itemCount,
        List<PreviewItem> items) {
}
