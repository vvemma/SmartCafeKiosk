package com.smartcafe.payment;

/**
 * 전략 패턴: 결제 수단별 결제/환불 알고리즘을 캡슐화한다.
 * 새로운 결제 수단(예: 카카오페이)은 이 인터페이스만 구현하면 Order 수정 없이 추가 가능하다 (OCP).
 */
public interface PaymentStrategy {
    PaymentResult pay(double amount);

    /** 결제가 성공한 금액을 같은 수단으로 환불(승인 취소)한다. */
    PaymentResult refund(double amount);

    String getMethodName();
}
