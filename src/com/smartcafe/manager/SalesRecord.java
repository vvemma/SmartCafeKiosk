package com.smartcafe.manager;

import java.time.LocalDateTime;
import java.util.List;

public final class SalesRecord {
    private final int orderNumber;
    private final double amount;
    private final String paymentMethod;
    private final LocalDateTime soldAt;
    private final List<String> menuNames;

    public SalesRecord(int orderNumber, double amount, String paymentMethod, LocalDateTime soldAt, List<String> menuNames) {
        this.orderNumber = orderNumber;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.soldAt = soldAt;
        this.menuNames = List.copyOf(menuNames);
    }

    public int getOrderNumber() { return orderNumber; }

    public double getAmount() { return amount; }

    public String getPaymentMethod() { return paymentMethod; }

    public LocalDateTime getSoldAt() { return soldAt; }

    /** 판매된 원본 메뉴 이름 목록 (수량만큼 반복). */
    public List<String> getMenuNames() { return menuNames; }
}
