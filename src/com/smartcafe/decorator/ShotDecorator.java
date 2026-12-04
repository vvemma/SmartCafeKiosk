package com.smartcafe.decorator;

import com.smartcafe.menu.Ingredient;
import com.smartcafe.menu.MenuItem;

import java.util.Map;

public class ShotDecorator extends OptionDecorator {
    public ShotDecorator(MenuItem wrapped) { super(wrapped); }

    @Override
    public String getOptionLabel() { return "샷 추가"; }

    @Override
    public double getOptionPrice() { return 500; }

    @Override
    protected void adjustIngredients(Map<Ingredient, Integer> ingredients) {
        ingredients.merge(Ingredient.COFFEE_BEAN, 1, Integer::sum);
    }
}
