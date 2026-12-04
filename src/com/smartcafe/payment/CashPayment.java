package com.smartcafe.payment;

import java.util.List;

public class CashPayment implements PaymentStrategy {
    private final double insertedAmount;
    private double change;

    public CashPayment(double insertedAmount) {
        this.insertedAmount = insertedAmount;
    }

    @Override
    public String getMethodName() { return "현금"; }

    public double getChange() { return change; }

    @Override
    public PaymentResult pay(double amount) {
        if (insertedAmount < amount) {
            return PaymentResult.failure(getMethodName(),
                    "투입 금액이 부족합니다. (부족액: " + Money.format(amount - insertedAmount) + ")");
        }
        change = insertedAmount - amount;
        return PaymentResult.success(getMethodName(), amount, "현금 결제가 완료되었습니다.", List.of(
                "받은 금액: " + Money.format(insertedAmount),
                "거스름돈: " + Money.format(change)));
    }

    @Override
    public PaymentResult refund(double amount) {
        return PaymentResult.success(getMethodName(), amount, "현금이 반환되었습니다.", List.of(
                "반환 금액: " + Money.format(amount)));
    }
}
