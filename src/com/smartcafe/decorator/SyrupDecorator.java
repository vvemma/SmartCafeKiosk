package com.smartcafe.decorator;

import com.smartcafe.menu.Ingredient;
import com.smartcafe.menu.MenuItem;

import java.util.Map;

public class SyrupDecorator extends OptionDecorator {
    public SyrupDecorator(MenuItem wrapped) { super(wrapped); }

    @Override
    public String getOptionLabel() { return "바닐라 시럽 추가"; }

    @Override
    public double getOptionPrice() { return 500; }

    @Override
    protected void adjustIngredients(Map<Ingredient, Integer> ingredients) {
        ingredients.merge(Ingredient.VANILLA_SYRUP, 1, Integer::sum);
    }
}
