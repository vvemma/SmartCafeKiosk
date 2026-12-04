package com.smartcafe.manager;

import com.smartcafe.order.Order;
import com.smartcafe.order.OrderObserver;
import com.smartcafe.payment.Member;

/**
 * 회원 포인트 적립 (Observer).
 * 결제 수단(카드/현금/포인트)과 무관하게 회원이 지정된 주문이면 결제 금액의 5%를 적립하고,
 * 주문이 취소되면 적립분을 회수한다. 결제 로직(Order/PaymentStrategy)은 수정하지 않고 기능을 추가한 예.
 */
public class RewardManager implements OrderObserver {
    public static final double REWARD_RATE = 0.05;

    public static int calculateReward(double paidAmount) {
        return (int) Math.floor(Math.round(paidAmount) * REWARD_RATE);
    }

    @Override
    public void onOrderConfirmed(Order order) {
        Member member = order.getMember();
        if (member == null) {
            return;
        }
        int reward = calculateReward(order.getPaymentResult().getAmount());
        member.addPoints(reward);
        order.setEarnedPoints(reward);
    }

    /** 적립분을 이미 사용했다면 남은 포인트까지만 회수한다. */
    @Override
    public void onOrderCancelled(Order order) {
        Member member = order.getMember();
        if (member == null || order.getEarnedPoints() == 0) {
            return;
        }
        synchronized (member) {
            member.usePoints(Math.min(order.getEarnedPoints(), member.getPoints()));
        }
    }
}
