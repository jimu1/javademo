package com.example.javademo.partner;

import java.math.BigDecimal;
import java.util.List;

/**
 * Raw partner order payload, deserialized with Fastjson (the same library the
 * partner integration uses in production). A plain bean rather than a record
 * because Fastjson 1.2.x predates Java record support.
 */
public class PartnerOrderRequest {

    private String orderNo;
    private String customerName;
    private BigDecimal totalAmount;
    private List<OrderItem> items;

    public String getOrderNo() {
        return orderNo;
    }

    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public void setItems(List<OrderItem> items) {
        this.items = items;
    }
}
