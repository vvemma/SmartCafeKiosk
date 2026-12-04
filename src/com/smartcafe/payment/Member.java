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

    synchronized void usePoints(int amount) {
        if (amount > points) {
            throw new IllegalStateException("포인트가 부족합니다.");
        }
        points -= amount;
    }

    synchronized void addPoints(int amount) { points += amount; }
}
