package com.smartcafe.manager;

import java.time.LocalDateTime;
import java.util.List;

public final class SalesRecord {
    private final int orderNumber;
    private final double amount;
    private final double discount;
    private final String paymentMethod;
    private final LocalDateTime soldAt;
    private final List<String> menuNames;
    private volatile boolean refunded;

    public SalesRecord(int orderNumber, double amount, double discount, String paymentMethod,
                       LocalDateTime soldAt, List<String> menuNames, boolean refunded) {
        this.orderNumber = orderNumber;
        this.amount = amount;
        this.discount = discount;
        this.paymentMethod = paymentMethod;
        this.soldAt = soldAt;
        this.menuNames = List.copyOf(menuNames);
        this.refunded = refunded;
    }

    public int getOrderNumber() { return orderNumber; }

    /** 실제 결제 금액 (쿠폰 할인 후). */
    public double getAmount() { return amount; }

    public double getDiscount() { return discount; }

    public String getPaymentMethod() { return paymentMethod; }

    public LocalDateTime getSoldAt() { return soldAt; }

    /** 판매된 원본 메뉴 이름 목록 (수량만큼 반복). */
    public List<String> getMenuNames() { return menuNames; }

    public boolean isRefunded() { return refunded; }

    void markRefunded() { refunded = true; }
}
