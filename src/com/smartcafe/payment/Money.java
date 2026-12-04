package com.smartcafe.payment;

import java.text.DecimalFormat;

public final class Money {
    private static final DecimalFormat FORMAT = new DecimalFormat("#,##0");

    private Money() {}

    public static String format(double amount) {
        synchronized (FORMAT) {
            return FORMAT.format(Math.round(amount)) + "원";
        }
    }
}
