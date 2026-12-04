package com.smartcafe.coupon;

import com.smartcafe.payment.Money;

/** 1회용 할인 쿠폰. 할인 금액 계산 방식은 하위 클래스가 결정한다 (다형성). */
public abstract class Coupon {
    private final String code;
    private final double minOrderAmount;
    private boolean used;

    protected Coupon(String code, double minOrderAmount) {
        this.code = code.toUpperCase();
        this.minOrderAmount = minOrderAmount;
    }

    public String getCode() { return code; }

    public double getMinOrderAmount() { return minOrderAmount; }

    public synchronized boolean isUsed() { return used; }

    /** 주문 금액 기준 할인액 (주문 금액을 넘지 않음). */
    public double calculateDiscount(double orderAmount) {
        return Math.max(0, Math.min(orderAmount, rawDiscount(orderAmount)));
    }

    protected abstract double rawDiscount(double orderAmount);

    /** 예: "1,000원 할인", "10% 할인" */
    public abstract String getBenefitLabel();

    /** 저장/복원용 유형 식별자. */
    public abstract String getType();

    /** 저장/복원용 값 (금액 또는 퍼센트). */
    public abstract double getValue();

    /** 사용할 수 없으면 사유를, 사용할 수 있으면 null 을 반환한다. */
    public synchronized String validate(double orderAmount) {
        if (used) {
            return "이미 사용된 쿠폰입니다.";
        }
        if (orderAmount < minOrderAmount) {
            return "최소 주문 금액(" + Money.format(minOrderAmount) + ") 이상부터 사용할 수 있습니다.";
        }
        return null;
    }

    public synchronized void markUsed() {
        if (used) {
            throw new IllegalStateException("이미 사용된 쿠폰입니다: " + code);
        }
        used = true;
    }

    /** 주문 취소 시 쿠폰을 다시 사용할 수 있게 되돌린다. */
    public synchronized void restore() { used = false; }

    public synchronized void setUsed(boolean used) { this.used = used; }
}
