package com.example.javademo.partner;

import java.math.BigDecimal;

/** A normalized line item in the order preview, with its computed subtotal. */
public record PreviewItem(String sku, String name, BigDecimal unitPrice, Integer quantity, BigDecimal subtotal) {
}
