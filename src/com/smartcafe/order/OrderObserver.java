package com.smartcafe.order;

/** 옵저버 패턴: 주문 확정/상태 변경/취소 이벤트를 수신하는 구독자. */
public interface OrderObserver {
    void onOrderConfirmed(Order order);

    default void onOrderStatusChanged(Order order) {}

    /** 결제가 환불된 뒤 호출된다. */
    default void onOrderCancelled(Order order) {}
}
