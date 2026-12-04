package com.smartcafe.order;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** 확정된 주문을 접수 순서대로 보관하는 주문 대기열 (Observer). */
public class OrderQueue implements OrderObserver {
    private final List<Order> orders = new ArrayList<>();
    private int lastNumber;

    /** 대기 번호를 1번부터 순서대로 발급한다. */
    public synchronized int issueNumber() {
        return ++lastNumber;
    }

    public synchronized int getLastNumber() { return lastNumber; }

    /** 저장된 마지막 번호부터 이어서 발급한다 (재시작 시 번호 중복 방지). */
    public synchronized void setLastNumber(int lastNumber) { this.lastNumber = lastNumber; }

    @Override
    public synchronized void onOrderConfirmed(Order order) {
        orders.add(order);
    }

    public synchronized List<Order> getAllOrders() {
        return Collections.unmodifiableList(new ArrayList<>(orders));
    }

    public synchronized List<Order> getActiveOrders() {
        return orders.stream().filter(o -> o.getStatus().isActive()).collect(Collectors.toList());
    }

    public synchronized Optional<Order> findByNumber(int orderNumber) {
        return orders.stream().filter(o -> o.getOrderNumber() == orderNumber).findFirst();
    }
}
