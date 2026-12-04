package com.smartcafe.menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.smartcafe.menu.Ingredient.*;

/** 키오스크에 진열되는 메뉴 카탈로그. */
public class MenuBoard {
    private final List<MenuItem> items = new ArrayList<>();

    public static MenuBoard createDefault() {
        MenuBoard board = new MenuBoard();
        board.add(new Coffee("아메리카노", 4000, Map.of(COFFEE_BEAN, 2)));
        board.add(new Coffee("카페라떼", 4500, Map.of(COFFEE_BEAN, 2, MILK, 1)));
        board.add(new Coffee("바닐라라떼", 5000, Map.of(COFFEE_BEAN, 2, MILK, 1, VANILLA_SYRUP, 1)));
        board.add(new Coffee("카페모카", 5000, Map.of(COFFEE_BEAN, 2, MILK, 1, CHOCOLATE_SAUCE, 1)));
        board.add(new NonCoffee("초코라떼", 4500, Map.of(MILK, 1, CHOCOLATE_SAUCE, 2)));
        board.add(new NonCoffee("녹차라떼", 4800, Map.of(MILK, 1, GREEN_TEA_POWDER, 1)));
        board.add(new NonCoffee("유자차", 4300, Map.of(CITRON_SYRUP, 2)));
        board.add(new Dessert("뉴욕 치즈케이크", 5500, CHEESECAKE));
        board.add(new Dessert("버터 크루아상", 3500, CROISSANT));
        board.add(new Dessert("마카롱", 2500, MACARON));
        return board;
    }

    public void add(MenuItem item) { items.add(item); }

    public List<MenuItem> getAll() { return Collections.unmodifiableList(items); }

    public List<MenuItem> getByCategory(Category category) {
        return items.stream().filter(i -> i.getCategory() == category).collect(Collectors.toList());
    }
}
