package com.smartcafe.coupon;

public class PercentCoupon extends Coupon {
    public static final String TYPE = "PERCENT";

    private final double percent;

    public PercentCoupon(String code, double percent, double minOrderAmount) {
        super(code, minOrderAmount);
        if (percent <= 0 || percent > 100) {
            throw new IllegalArgumentException("할인율은 0 초과 100 이하여야 합니다.");
        }
        this.percent = percent;
    }

    /** 원 단위 미만은 버린다. */
    @Override
    protected double rawDiscount(double orderAmount) { return Math.floor(orderAmount * percent / 100); }

    @Override
    public String getBenefitLabel() { return (int) percent + "% 할인"; }

    @Override
    public String getType() { return TYPE; }

    @Override
    public double getValue() { return percent; }
}
