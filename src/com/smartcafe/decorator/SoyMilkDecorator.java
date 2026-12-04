package com.smartcafe.decorator;

import com.smartcafe.menu.Ingredient;
import com.smartcafe.menu.MenuItem;

import java.util.Map;

/** 우유를 두유로 변경한다 (우유 사용량만큼 두유로 대체). */
public class SoyMilkDecorator extends OptionDecorator {
    public SoyMilkDecorator(MenuItem wrapped) { super(wrapped); }

    @Override
    public String getOptionLabel() { return "두유 변경"; }

    @Override
    public double getOptionPrice() { return 500; }

    @Override
    protected void adjustIngredients(Map<Ingredient, Integer> ingredients) {
        Integer milk = ingredients.remove(Ingredient.MILK);
        if (milk != null && milk > 0) {
            ingredients.merge(Ingredient.SOY_MILK, milk, Integer::sum);
        }
    }
}
