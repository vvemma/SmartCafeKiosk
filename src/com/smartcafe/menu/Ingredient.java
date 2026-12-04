package com.smartcafe.menu;

public enum Ingredient {
    COFFEE_BEAN("원두", "샷"),
    MILK("우유", "잔"),
    SOY_MILK("두유", "잔"),
    VANILLA_SYRUP("바닐라 시럽", "펌프"),
    CHOCOLATE_SAUCE("초코 소스", "펌프"),
    GREEN_TEA_POWDER("녹차 파우더", "스쿱"),
    CITRON_SYRUP("유자청", "스쿱"),
    WHIPPED_CREAM("휘핑크림", "회"),
    ICE("얼음", "컵"),
    CUP("컵", "개"),
    CHEESECAKE("치즈케이크", "조각"),
    CROISSANT("크루아상", "개"),
    MACARON("마카롱", "개");

    private final String displayName;
    private final String unit;

    Ingredient(String displayName, String unit) {
        this.displayName = displayName;
        this.unit = unit;
    }

    public String getDisplayName() { return displayName; }

    public String getUnit() { return unit; }
}
