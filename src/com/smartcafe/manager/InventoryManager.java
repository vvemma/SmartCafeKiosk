package com.smartcafe.manager;

import com.smartcafe.menu.Ingredient;
import com.smartcafe.menu.MenuItem;
import com.smartcafe.order.Order;
import com.smartcafe.order.OrderObserver;
import com.smartcafe.order.OrderStatus;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * 재고 관리자 (Singleton + Observer).
 * 주문 확정 알림을 받으면 해당 주문의 재료를 자동 차감하고,
 * 제조 시작 전(WAITING)에 취소된 주문은 재료를 다시 복원한다.
 */
public final class InventoryManager implements OrderObserver {
    public static final int LOW_STOCK_THRESHOLD = 5;

    private static final InventoryManager INSTANCE = new InventoryManager();

    private final Map<Ingredient, Integer> stock = new EnumMap<>(Ingredient.class);

    private InventoryManager() {
        reset();
    }

    public static InventoryManager getInstance() { return INSTANCE; }

    /** 영업 시작 시 기본 재고로 초기화한다. */
    public synchronized void reset() {
        stock.clear();
        stock.put(Ingredient.COFFEE_BEAN, 100);
        stock.put(Ingredient.MILK, 30);
        stock.put(Ingredient.SOY_MILK, 10);
        stock.put(Ingredient.VANILLA_SYRUP, 30);
        stock.put(Ingredient.CHOCOLATE_SAUCE, 20);
        stock.put(Ingredient.GREEN_TEA_POWDER, 10);
        stock.put(Ingredient.CITRON_SYRUP, 10);
        stock.put(Ingredient.WHIPPED_CREAM, 15);
        stock.put(Ingredient.ICE, 50);
        stock.put(Ingredient.CUP, 60);
        stock.put(Ingredient.CHEESECAKE, 5);
        stock.put(Ingredient.CROISSANT, 8);
        stock.put(Ingredient.MACARON, 12);
    }

    public synchronized int getStock(Ingredient ingredient) {
        return stock.getOrDefault(ingredient, 0);
    }

    public synchronized Map<Ingredient, Integer> getAllStock() {
        return Collections.unmodifiableMap(new EnumMap<>(stock));
    }

    public synchronized void setStock(Ingredient ingredient, int quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("재고는 0 이상이어야 합니다.");
        }
        stock.put(ingredient, quantity);
    }

    /** 입고(충전) 처리. */
    public synchronized void restock(Ingredient ingredient, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("입고 수량은 1 이상이어야 합니다.");
        }
        stock.merge(ingredient, quantity, Integer::sum);
    }

    public synchronized boolean canFulfill(Map<Ingredient, Integer> required) {
        return required.entrySet().stream().allMatch(e -> getStock(e.getKey()) >= e.getValue());
    }

    /** 재고가 0 이 되어 1개도 만들 수 없으면 품절. */
    public boolean isSoldOut(MenuItem item) {
        return !canFulfill(item.getIngredients());
    }

    public synchronized void consume(Map<Ingredient, Integer> required) {
        if (!canFulfill(required)) {
            throw new IllegalStateException("재고가 부족하여 차감할 수 없습니다.");
        }
        required.forEach((ing, qty) -> stock.merge(ing, -qty, Integer::sum));
    }

    @Override
    public void onOrderConfirmed(Order order) {
        consume(order.getRequiredIngredients());
    }

    /** 제조 중(PREPARING)에 취소된 주문은 재료가 이미 사용되었으므로 복원하지 않는다. */
    @Override
    public synchronized void onOrderCancelled(Order order) {
        if (order.getCancelledFrom() == OrderStatus.WAITING) {
            order.getRequiredIngredients().forEach((ing, qty) -> stock.merge(ing, qty, Integer::sum));
        }
    }
}
