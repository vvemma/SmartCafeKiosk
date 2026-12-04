package com.smartcafe.menu;

import java.util.EnumMap;
import java.util.Map;

public class Dessert extends MenuItem {
    private final Ingredient stockItem;

    public Dessert(String name, double basePrice, Ingredient stockItem) {
        super(name, basePrice, Category.DESSERT);
        this.stockItem = stockItem;
    }

    @Override
    public String getDescription() { return name; }

    @Override
    public double getCost() { return basePrice; }

    @Override
    public Map<Ingredient, Integer> getIngredients() {
        Map<Ingredient, Integer> result = new EnumMap<>(Ingredient.class);
        result.put(stockItem, 1);
        return result;
    }
}
