package com.smartcafe.menu;

public enum Category {
    COFFEE("Coffee", "커피"),
    NON_COFFEE("NonCoffee", "논커피"),
    DESSERT("Dessert", "디저트");

    private final String code;
    private final String koreanName;

    Category(String code, String koreanName) {
        this.code = code;
        this.koreanName = koreanName;
    }

    public String getCode() { return code; }

    public String getKoreanName() { return koreanName; }

    @Override
    public String toString() { return code + "(" + koreanName + ")"; }
}
