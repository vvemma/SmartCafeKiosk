package com.smartcafe.menu;

import java.util.Map;

/**
 * 모든 메뉴(음료/디저트)와 옵션 데코레이터의 공통 상위 타입.
 * Order 는 구체 타입을 몰라도 getCost()/getDescription() 을 다형적으로 호출한다.
 */
public abstract class MenuItem {
    protected final String name;
    protected final double basePrice;
    protected final Category category;

    protected MenuItem(String name, double basePrice, Category category) {
        this.name = name;
        this.basePrice = basePrice;
        this.category = category;
    }

    public String getName() { return name; }

    public double getBasePrice() { return basePrice; }

    public Category getCategory() { return category; }

    public abstract String getDescription();

    public abstract double getCost();

    /** 이 메뉴 1개를 만드는 데 필요한 재료 목록 (재고 차감/품절 판단에 사용). */
    public abstract Map<Ingredient, Integer> getIngredients();

    /** 데코레이터로 감싸진 경우 가장 안쪽의 원본 메뉴를 반환한다. */
    public MenuItem getBaseItem() { return this; }

    @Override
    public String toString() { return getDescription(); }
}
