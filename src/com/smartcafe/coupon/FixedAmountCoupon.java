package com.smartcafe.coupon;

import com.smartcafe.payment.Money;

public class FixedAmountCoupon extends Coupon {
    public static final String TYPE = "FIXED";

    private final double amount;

    public FixedAmountCoupon(String code, double amount, double minOrderAmount) {
        super(code, minOrderAmount);
        this.amount = amount;
    }

    @Override
    protected double rawDiscount(double orderAmount) { return amount; }

    @Override
    public String getBenefitLabel() { return Money.format(amount) + " 할인"; }

    @Override
    public String getType() { return TYPE; }

    @Override
    public double getValue() { return amount; }
}
