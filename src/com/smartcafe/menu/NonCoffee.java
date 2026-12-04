package com.smartcafe.menu;

import java.util.Map;

public class NonCoffee extends Beverage {
    public NonCoffee(String name, double basePrice, Map<Ingredient, Integer> recipe) {
        this(name, basePrice, recipe, Temperature.HOT, Size.REGULAR);
    }

    public NonCoffee(String name, double basePrice, Map<Ingredient, Integer> recipe,
                     Temperature temperature, Size size) {
        super(name, basePrice, Category.NON_COFFEE, recipe, temperature, size);
    }

    @Override
    public Beverage withOptions(Temperature temperature, Size size) {
        return new NonCoffee(name, basePrice, getRecipe(), temperature, size);
    }
}
