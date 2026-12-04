package com.smartcafe.order;

public enum OrderStatus {
    PENDING_PAYMENT("결제 대기"),
    WAITING("주문 접수(대기)"),
    PREPARING("제조 중"),
    READY_FOR_PICKUP("픽업 대기"),
    COMPLETED("완료"),
    CANCELLED("취소/환불");

    private final String label;

    OrderStatus(String label) { this.label = label; }

    public String getLabel() { return label; }

    /** 관리자 화면에서 진행 가능한 다음 상태. 더 이상 진행할 수 없으면 null. */
    /** 제조가 끝나기 전(접수/제조 중)에만 취소할 수 있다. */
    public boolean isCancellable() {
        return this == WAITING || this == PREPARING;
    }

    /** 처리 중(완료/취소 전)인 주문인지 여부. */
    public boolean isActive() {
        return this == WAITING || this == PREPARING || this == READY_FOR_PICKUP;
    }

    public OrderStatus next() {
        switch (this) {
            case WAITING: return PREPARING;
            case PREPARING: return READY_FOR_PICKUP;
            case READY_FOR_PICKUP: return COMPLETED;
            default: return null;
        }
    }
}
