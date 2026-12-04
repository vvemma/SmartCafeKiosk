package com.smartcafe.menu;

import java.util.EnumMap;
import java.util.Map;

/** 온도/사이즈 선택이 가능한 음료의 공통 부모. */
public abstract class Beverage extends MenuItem {
    private final Map<Ingredient, Integer> recipe;
    private final Temperature temperature;
    private final Size size;

    protected Beverage(String name, double basePrice, Category category,
                       Map<Ingredient, Integer> recipe, Temperature temperature, Size size) {
        super(name, basePrice, category);
        this.recipe = new EnumMap<>(Ingredient.class);
        this.recipe.putAll(recipe);
        this.temperature = temperature;
        this.size = size;
    }

    public Temperature getTemperature() { return temperature; }

    public Size getSize() { return size; }

    protected Map<Ingredient, Integer> getRecipe() { return new EnumMap<>(recipe); }

    /** 같은 메뉴를 지정한 온도/사이즈로 새로 만든다 (카탈로그 원본은 변경하지 않음). */
    public abstract Beverage withOptions(Temperature temperature, Size size);

    @Override
    public String getDescription() {
        return name + "(" + temperature + "/" + size.getLabel() + ")";
    }

    @Override
    public double getCost() {
        return basePrice + size.getExtraPrice();
    }

    @Override
    public Map<Ingredient, Integer> getIngredients() {
        Map<Ingredient, Integer> result = getRecipe();
        result.merge(Ingredient.CUP, 1, Integer::sum);
        if (temperature == Temperature.ICE) {
            result.merge(Ingredient.ICE, 1, Integer::sum);
        }
        return result;
    }
}
