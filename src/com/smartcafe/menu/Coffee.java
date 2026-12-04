package com.smartcafe.menu;

import java.util.Map;

public class Coffee extends Beverage {
    public Coffee(String name, double basePrice, Map<Ingredient, Integer> recipe) {
        this(name, basePrice, recipe, Temperature.HOT, Size.REGULAR);
    }

    public Coffee(String name, double basePrice, Map<Ingredient, Integer> recipe,
                  Temperature temperature, Size size) {
        super(name, basePrice, Category.COFFEE, recipe, temperature, size);
    }

    @Override
    public Beverage withOptions(Temperature temperature, Size size) {
        return new Coffee(name, basePrice, getRecipe(), temperature, size);
    }
}
