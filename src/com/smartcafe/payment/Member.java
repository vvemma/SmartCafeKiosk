package com.smartcafe.payment;

public class Member {
    private final String phone;
    private final String name;
    private int points;

    public Member(String phone, String name, int points) {
        this.phone = phone;
        this.name = name;
        this.points = points;
    }

    public String getPhone() { return phone; }

    public String getName() { return name; }

    public synchronized int getPoints() { return points; }

    public synchronized void usePoints(int amount) {
        if (amount < 0 || amount > points) {
            throw new IllegalStateException("포인트가 부족합니다.");
        }
        points -= amount;
    }

    public synchronized void addPoints(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("적립 포인트는 0 이상이어야 합니다.");
        }
        points += amount;
    }
}
