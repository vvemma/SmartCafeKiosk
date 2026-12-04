package com.smartcafe.payment;

import java.util.List;
import java.util.Optional;

/**
 * 회원 포인트로 결제한다. 5% 적립은 결제 수단과 무관하게 RewardManager(Observer)가 처리한다.
 */
public class PointPayment implements PaymentStrategy {
    private final MemberRepository memberRepository;
    private final String phone;
    private Member payer;

    public PointPayment(MemberRepository memberRepository, String phone) {
        this.memberRepository = memberRepository;
        this.phone = phone;
    }

    @Override
    public String getMethodName() { return "포인트"; }

    public Optional<Member> findMember() { return memberRepository.findByPhone(phone); }

    @Override
    public PaymentResult pay(double amount) {
        Optional<Member> found = findMember();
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
            payer = member;
            return PaymentResult.success(getMethodName(), amount, "포인트 결제가 완료되었습니다.", List.of(
                    "회원: " + member.getName() + " (" + member.getPhone() + ")",
                    "사용 포인트: " + price + "P"));
        }
    }

    @Override
    public PaymentResult refund(double amount) {
        if (payer == null) {
            return PaymentResult.failure(getMethodName(), "결제 내역이 없어 환불할 수 없습니다.");
        }
        int points = (int) Math.round(amount);
        payer.addPoints(points);
        return PaymentResult.success(getMethodName(), amount, "사용한 포인트가 복원되었습니다.", List.of(
                "복원 포인트: " + points + "P"));
    }
}
