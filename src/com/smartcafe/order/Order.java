package com.smartcafe.order;

import com.smartcafe.coupon.Coupon;
import com.smartcafe.menu.Ingredient;
import com.smartcafe.menu.MenuItem;
import com.smartcafe.payment.Member;
import com.smartcafe.payment.PaymentResult;
import com.smartcafe.payment.PaymentStrategy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;

/**
 * 장바구니이자 주문. 옵저버 패턴의 Subject 역할을 한다.
 * 결제 수단은 PaymentStrategy 인터페이스에만 의존하므로 결제 수단이 늘어나도 수정할 필요가 없다.
 */
public class Order {
    private final List<MenuItem> items = new ArrayList<>();
    private final List<OrderObserver> observers = new ArrayList<>();
    private final IntSupplier orderNumberIssuer;
    private OrderStatus status = OrderStatus.PENDING_PAYMENT;
    private PaymentStrategy paymentStrategy;
    private PaymentResult paymentResult;
    private PaymentResult refundResult;
    private OrderStatus cancelledFrom;
    private Coupon coupon;
    private Member member;
    private int earnedPoints;
    private int orderNumber;
    private LocalDateTime orderedAt;

    /** @param orderNumberIssuer 결제 성공 시 대기 번호를 발급하는 함수 (예: OrderQueue::issueNumber) */
    public Order(IntSupplier orderNumberIssuer) {
        this.orderNumberIssuer = orderNumberIssuer;
    }

    public void addObserver(OrderObserver observer) { observers.add(observer); }

    public void removeObserver(OrderObserver observer) { observers.remove(observer); }

    public void addItem(MenuItem item, int quantity) {
        ensureEditable();
        if (quantity <= 0) {
            throw new IllegalArgumentException("수량은 1 이상이어야 합니다.");
        }
        for (int i = 0; i < quantity; i++) {
            items.add(item);
        }
    }

    /** getLines() 기준 index 의 줄(동일 구성 메뉴 전체)을 삭제한다. */
    public void removeLine(int index) {
        ensureEditable();
        List<OrderLine> lines = getLines();
        if (index < 0 || index >= lines.size()) {
            throw new IndexOutOfBoundsException("잘못된 항목 번호입니다.");
        }
        String description = lines.get(index).getItem().getDescription();
        items.removeIf(i -> i.getDescription().equals(description));
    }

    public void clear() {
        ensureEditable();
        items.clear();
    }

    public List<MenuItem> getItems() { return Collections.unmodifiableList(items); }

    public boolean isEmpty() { return items.isEmpty(); }

    public List<OrderLine> getLines() {
        Map<String, OrderLine> grouped = new LinkedHashMap<>();
        for (MenuItem item : items) {
            grouped.merge(item.getDescription(), new OrderLine(item, 1),
                    (a, b) -> new OrderLine(a.getItem(), a.getQuantity() + 1));
        }
        return new ArrayList<>(grouped.values());
    }

    /** 다형성: 구체 타입(Coffee/Dessert/데코레이터)과 무관하게 getCost() 로 합산한다. */
    public double getSubtotal() {
        return items.stream().mapToDouble(MenuItem::getCost).sum();
    }

    public double getDiscount() {
        return coupon == null ? 0 : coupon.calculateDiscount(getSubtotal());
    }

    /** 실제 결제 금액 = 상품 합계 - 쿠폰 할인. */
    public double getTotal() {
        return getSubtotal() - getDiscount();
    }

    /** 쿠폰을 적용한다. 사용할 수 없으면 IllegalStateException(사유 포함). */
    public void applyCoupon(Coupon coupon) {
        ensureEditable();
        String error = coupon.validate(getSubtotal());
        if (error != null) {
            throw new IllegalStateException(error);
        }
        this.coupon = coupon;
    }

    public void removeCoupon() {
        ensureEditable();
        this.coupon = null;
    }

    /** 포인트를 적립받을 회원을 지정한다 (결제 수단과 무관). */
    public void setMember(Member member) {
        ensureEditable();
        this.member = member;
    }

    public Map<Ingredient, Integer> getRequiredIngredients() {
        Map<Ingredient, Integer> total = new EnumMap<>(Ingredient.class);
        for (MenuItem item : items) {
            item.getIngredients().forEach((ing, qty) -> total.merge(ing, qty, Integer::sum));
        }
        return total;
    }

    /**
     * 결제를 시도하고, 성공하면 주문 번호를 발급한 뒤 등록된 옵저버(재고/매출/주문 대기열)에 알린다.
     */
    public PaymentResult checkout(PaymentStrategy strategy) {
        ensureEditable();
        if (items.isEmpty()) {
            return PaymentResult.failure(strategy.getMethodName(), "장바구니가 비어 있습니다.");
        }
        if (coupon != null) {
            String error = coupon.validate(getSubtotal());
            if (error != null) {
                return PaymentResult.failure(strategy.getMethodName(), "쿠폰 " + coupon.getCode() + ": " + error);
            }
        }
        PaymentResult result = strategy.pay(getTotal());
        if (!result.isSuccess()) {
            return result;
        }
        this.paymentStrategy = strategy;
        this.paymentResult = result;
        this.orderNumber = orderNumberIssuer.getAsInt();
        this.orderedAt = LocalDateTime.now();
        this.status = OrderStatus.WAITING;
        if (coupon != null) {
            coupon.markUsed();
        }
        for (OrderObserver observer : new ArrayList<>(observers)) {
            observer.onOrderConfirmed(this);
        }
        return result;
    }

    public void advanceStatus() {
        OrderStatus next = status.next();
        if (next == null) {
            throw new IllegalStateException("'" + status.getLabel() + "' 상태에서는 더 진행할 수 없습니다.");
        }
        status = next;
        for (OrderObserver observer : new ArrayList<>(observers)) {
            observer.onOrderStatusChanged(this);
        }
    }

    /**
     * 주문을 취소하고 같은 결제 수단으로 환불한다. 환불 성공 시 옵저버에 알려
     * 매출 취소, 적립 포인트 회수, (제조 전이면) 재고 복원을 수행한다.
     */
    public PaymentResult cancel() {
        if (!status.isCancellable()) {
            throw new IllegalStateException("'" + status.getLabel() + "' 상태의 주문은 취소할 수 없습니다.");
        }
        PaymentResult refund = paymentStrategy.refund(paymentResult.getAmount());
        if (!refund.isSuccess()) {
            return refund;
        }
        this.refundResult = refund;
        this.cancelledFrom = status;
        this.status = OrderStatus.CANCELLED;
        if (coupon != null) {
            coupon.restore();
        }
        for (OrderObserver observer : new ArrayList<>(observers)) {
            observer.onOrderCancelled(this);
        }
        return refund;
    }

    private void ensureEditable() {
        if (status != OrderStatus.PENDING_PAYMENT) {
            throw new IllegalStateException("이미 결제된 주문은 변경할 수 없습니다.");
        }
    }

    public OrderStatus getStatus() { return status; }

    public PaymentStrategy getPaymentStrategy() { return paymentStrategy; }

    public PaymentResult getPaymentResult() { return paymentResult; }

    public PaymentResult getRefundResult() { return refundResult; }

    /** 취소 직전 상태 (취소되지 않았으면 null). */
    public OrderStatus getCancelledFrom() { return cancelledFrom; }

    public Coupon getCoupon() { return coupon; }

    public Member getMember() { return member; }

    public int getEarnedPoints() { return earnedPoints; }

    /** RewardManager 가 적립 결과를 기록한다. */
    public void setEarnedPoints(int earnedPoints) { this.earnedPoints = earnedPoints; }

    public int getOrderNumber() { return orderNumber; }

    public String getDisplayNumber() { return String.format("%03d", orderNumber); }

    public LocalDateTime getOrderedAt() { return orderedAt; }
}
