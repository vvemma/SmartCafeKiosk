package com.smartcafe.payment;

import java.util.Collections;
import java.util.List;

public final class PaymentResult {
    private final boolean success;
    private final String methodName;
    private final double amount;
    private final String message;
    private final List<String> details;

    private PaymentResult(boolean success, String methodName, double amount, String message, List<String> details) {
        this.success = success;
        this.methodName = methodName;
        this.amount = amount;
        this.message = message;
        this.details = List.copyOf(details);
    }

    public static PaymentResult success(String methodName, double amount, String message, List<String> details) {
        return new PaymentResult(true, methodName, amount, message, details);
    }

    public static PaymentResult failure(String methodName, String message) {
        return new PaymentResult(false, methodName, 0, message, Collections.emptyList());
    }

    public boolean isSuccess() { return success; }

    public String getMethodName() { return methodName; }

    public double getAmount() { return amount; }

    public String getMessage() { return message; }

    /** 영수증에 출력할 결제 상세 (승인번호, 거스름돈, 적립 포인트 등). */
    public List<String> getDetails() { return details; }
}
