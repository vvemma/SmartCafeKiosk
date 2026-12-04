package com.smartcafe.decorator;

import com.smartcafe.menu.Ingredient;
import com.smartcafe.menu.MenuItem;

import java.util.Map;

/**
 * 데코레이터 패턴의 추상 데코레이터.
 * MenuItem 을 상속(is-a)하면서 동시에 MenuItem 을 감싸(has-a, aggregation) 가격/설명/재료를 확장한다.
 */
public abstract class OptionDecorator extends MenuItem {
    protected final MenuItem wrapped;

    protected OptionDecorator(MenuItem wrapped) {
        super(wrapped.getName(), wrapped.getBasePrice(), wrapped.getCategory());
        this.wrapped = wrapped;
    }

    public MenuItem getWrapped() { return wrapped; }

    public abstract String getOptionLabel();

    public abstract double getOptionPrice();

    /** 옵션에 따라 필요한 재료를 추가/변경한다. */
    protected abstract void adjustIngredients(Map<Ingredient, Integer> ingredients);

    @Override
    public String getDescription() {
        return wrapped.getDescription() + " + " + getOptionLabel();
    }

    @Override
    public double getCost() {
        return wrapped.getCost() + getOptionPrice();
    }

    @Override
    public Map<Ingredient, Integer> getIngredients() {
        Map<Ingredient, Integer> ingredients = wrapped.getIngredients();
        adjustIngredients(ingredients);
        return ingredients;
    }

    @Override
    public MenuItem getBaseItem() {
        return wrapped.getBaseItem();
    }
}
