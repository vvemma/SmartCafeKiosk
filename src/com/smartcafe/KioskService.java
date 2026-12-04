package com.smartcafe;

import com.smartcafe.manager.InventoryManager;
import com.smartcafe.manager.SalesManager;
import com.smartcafe.menu.Ingredient;
import com.smartcafe.menu.MenuBoard;
import com.smartcafe.menu.MenuItem;
import com.smartcafe.order.Order;
import com.smartcafe.order.OrderQueue;
import com.smartcafe.payment.MemberRepository;
import com.smartcafe.payment.PaymentResult;
import com.smartcafe.payment.PaymentStrategy;

import java.util.Map;

/** UI 와 도메인 객체 사이의 진입점(Facade). 주문 생성 시 옵저버를 등록한다. */
public class KioskService {
    public static final String DEFAULT_ADMIN_PASSWORD = "1234";

    private final MenuBoard menuBoard;
    private final MemberRepository memberRepository;
    private final OrderQueue orderQueue = new OrderQueue();
    private final InventoryManager inventory = InventoryManager.getInstance();
    private final SalesManager sales = SalesManager.getInstance();
    private final String adminPassword;

    public KioskService(MenuBoard menuBoard, MemberRepository memberRepository, String adminPassword) {
        this.menuBoard = menuBoard;
        this.memberRepository = memberRepository;
        this.adminPassword = adminPassword;
    }

    public static KioskService createDefault() {
        return new KioskService(MenuBoard.createDefault(), MemberRepository.createDefault(), DEFAULT_ADMIN_PASSWORD);
    }

    public Order newOrder() {
        Order order = new Order(orderQueue::issueNumber);
        order.addObserver(inventory);
        order.addObserver(sales);
        order.addObserver(orderQueue);
        return order;
    }

    public boolean isSoldOut(MenuItem catalogItem) {
        return inventory.isSoldOut(catalogItem);
    }

    /** 장바구니에 이미 담긴 수량까지 고려하여 추가 가능한지 확인한다. */
    public boolean canAddToOrder(Order order, MenuItem item, int quantity) {
        Map<Ingredient, Integer> required = order.getRequiredIngredients();
        item.getIngredients().forEach((ing, qty) -> required.merge(ing, qty * quantity, Integer::sum));
        return inventory.canFulfill(required);
    }

    /** 재고를 재확인한 뒤 결제한다. 결제 성공 시 옵저버가 재고 차감/매출 기록/대기열 등록을 수행한다. */
    public PaymentResult checkout(Order order, PaymentStrategy strategy) {
        synchronized (inventory) {
            if (!inventory.canFulfill(order.getRequiredIngredients())) {
                return PaymentResult.failure(strategy.getMethodName(),
                        "결제 전 재고 확인 결과 일부 재료가 부족합니다. 장바구니를 확인해 주세요.");
            }
            return order.checkout(strategy);
        }
    }

    public boolean verifyAdmin(String password) {
        return adminPassword.equals(password);
    }

    public MenuBoard getMenuBoard() { return menuBoard; }

    public MemberRepository getMemberRepository() { return memberRepository; }

    public OrderQueue getOrderQueue() { return orderQueue; }

    public InventoryManager getInventory() { return inventory; }

    public SalesManager getSales() { return sales; }
}
