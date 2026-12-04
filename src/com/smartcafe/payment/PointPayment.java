package com.smartcafe.payment;

import java.util.List;
import java.util.Optional;

/** 회원 포인트로 결제하고, 결제 금액의 5%를 다시 적립한다. */
public class PointPayment implements PaymentStrategy {
    public static final double REWARD_RATE = 0.05;

    private final MemberRepository memberRepository;
    private final String phone;

    public PointPayment(MemberRepository memberRepository, String phone) {
        this.memberRepository = memberRepository;
        this.phone = phone;
    }

    @Override
    public String getMethodName() { return "포인트"; }

    @Override
    public PaymentResult pay(double amount) {
        Optional<Member> found = memberRepository.findByPhone(phone);
        if (found.isEmpty()) {
            return PaymentResult.failure(getMethodName(), "등록되지 않은 회원입니다: " + phone);
        }
        Member member = found.get();
        int price = (int) Math.round(amount);
        synchronized (member) {
            if (member.getPoints() < price) {
                return PaymentResult.failure(getMethodName(), "포인트가 부족합니다. (보유: "
                        + member.getPoints() + "P, 필요: " + price + "P)");
            }
            member.usePoints(price);
            int reward = (int) Math.floor(price * REWARD_RATE);
            member.addPoints(reward);
            return PaymentResult.success(getMethodName(), amount, "포인트 결제가 완료되었습니다.", List.of(
                    "회원: " + member.getName() + " (" + member.getPhone() + ")",
                    "사용 포인트: " + price + "P",
                    "적립 포인트(5%): " + reward + "P",
                    "잔여 포인트: " + member.getPoints() + "P"));
        }
    }
}
