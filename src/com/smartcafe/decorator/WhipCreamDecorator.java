package com.smartcafe.decorator;

import com.smartcafe.menu.Ingredient;
import com.smartcafe.menu.MenuItem;

import java.util.Map;

public class WhipCreamDecorator extends OptionDecorator {
    public WhipCreamDecorator(MenuItem wrapped) { super(wrapped); }

    @Override
    public String getOptionLabel() { return "휘핑크림 추가"; }

    @Override
    public double getOptionPrice() { return 700; }

    @Override
    protected void adjustIngredients(Map<Ingredient, Integer> ingredients) {
        ingredients.merge(Ingredient.WHIPPED_CREAM, 1, Integer::sum);
    }
}
