package com.smartcafe.payment;

import java.util.List;
import java.util.Random;

public class CardPayment implements PaymentStrategy {
    /** 국내 카드사 관행: 5만원 이상부터 할부 가능. */
    public static final double MIN_INSTALLMENT_AMOUNT = 50000;
    public static final int MAX_INSTALLMENT_MONTHS = 12;

    private static final Random RANDOM = new Random();

    private final String cardNumber;
    private final int installmentMonths;
    private String approvalNo;

    /** @param installmentMonths 0 이면 일시불, 2~12 이면 할부 개월 수 */
    public CardPayment(String cardNumber, int installmentMonths) {
        this.cardNumber = cardNumber == null ? "" : cardNumber.replaceAll("[\\s-]", "");
        this.installmentMonths = installmentMonths;
    }

    @Override
    public String getMethodName() { return "신용카드"; }

    @Override
    public PaymentResult pay(double amount) {
        if (!cardNumber.matches("\\d{16}")) {
            return PaymentResult.failure(getMethodName(), "카드 번호는 숫자 16자리여야 합니다.");
        }
        if (installmentMonths != 0 && (installmentMonths < 2 || installmentMonths > MAX_INSTALLMENT_MONTHS)) {
            return PaymentResult.failure(getMethodName(), "할부 개월 수는 0(일시불) 또는 2~12 사이여야 합니다.");
        }
        if (installmentMonths != 0 && amount < MIN_INSTALLMENT_AMOUNT) {
            return PaymentResult.failure(getMethodName(),
                    "할부는 " + Money.format(MIN_INSTALLMENT_AMOUNT) + " 이상 결제 시에만 가능합니다.");
        }
        approvalNo = String.format("%08d", RANDOM.nextInt(100_000_000));
        String plan = installmentMonths == 0 ? "일시불" : installmentMonths + "개월 할부";
        return PaymentResult.success(getMethodName(), amount, "카드 승인이 완료되었습니다.", List.of(
                "카드번호: " + maskedNumber(),
                "할부: " + plan,
                "승인번호: " + approvalNo));
    }

    @Override
    public PaymentResult refund(double amount) {
        if (approvalNo == null) {
            return PaymentResult.failure(getMethodName(), "승인 내역이 없어 취소할 수 없습니다.");
        }
        return PaymentResult.success(getMethodName(), amount, "카드 승인이 취소되었습니다.", List.of(
                "카드번호: " + maskedNumber(),
                "원승인번호: " + approvalNo,
                "취소금액: " + Money.format(amount)));
    }

    private String maskedNumber() {
        return cardNumber.substring(0, 4) + "-****-****-" + cardNumber.substring(12);
    }
}
