package com.smartcafe.decorator;

import com.smartcafe.menu.Beverage;
import com.smartcafe.menu.Category;
import com.smartcafe.menu.Ingredient;
import com.smartcafe.menu.MenuItem;

import java.util.function.Function;

/** 키오스크 화면에 노출되는 옵션 목록과 각 옵션을 적용하는 데코레이터 생성 함수. */
public enum OptionType {
    EXTRA_SHOT("샷 추가", 500, true, ShotDecorator::new),
    VANILLA_SYRUP("바닐라 시럽", 500, true, SyrupDecorator::new),
    WHIPPED_CREAM("휘핑크림", 700, false, WhipCreamDecorator::new),
    SOY_MILK("두유 변경", 500, false, SoyMilkDecorator::new);

    private final String label;
    private final double price;
    private final boolean stackable;
    private final Function<MenuItem, OptionDecorator> factory;

    OptionType(String label, double price, boolean stackable, Function<MenuItem, OptionDecorator> factory) {
        this.label = label;
        this.price = price;
        this.stackable = stackable;
        this.factory = factory;
    }

    public String getLabel() { return label; }

    public double getPrice() { return price; }

    /** 같은 옵션을 여러 번 적용할 수 있는지 여부 (예: 샷 2번 추가). */
    public boolean isStackable() { return stackable; }

    public boolean isApplicableTo(MenuItem item) {
        if (!(item.getBaseItem() instanceof Beverage)) {
            return false;
        }
        switch (this) {
            case EXTRA_SHOT:
                return item.getCategory() == Category.COFFEE;
            case SOY_MILK:
                return item.getIngredients().getOrDefault(Ingredient.MILK, 0) > 0;
            default:
                return true;
        }
    }

    public MenuItem apply(MenuItem item) {
        if (!isApplicableTo(item)) {
            throw new IllegalArgumentException(label + " 옵션은 " + item.getName() + "에 적용할 수 없습니다.");
        }
        return factory.apply(item);
    }
}
