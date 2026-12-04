package com.smartcafe.menu;

public enum Size {
    REGULAR("Regular", 0),
    LARGE("Large", 500);

    private final String label;
    private final double extraPrice;

    Size(String label, double extraPrice) {
        this.label = label;
        this.extraPrice = extraPrice;
    }

    public String getLabel() { return label; }

    public double getExtraPrice() { return extraPrice; }
}
