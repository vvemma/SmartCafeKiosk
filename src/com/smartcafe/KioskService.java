package com.smartcafe;

import com.smartcafe.coupon.CouponRepository;
import com.smartcafe.manager.InventoryManager;
import com.smartcafe.manager.RewardManager;
import com.smartcafe.manager.SalesManager;
import com.smartcafe.menu.Ingredient;
import com.smartcafe.menu.MenuBoard;
import com.smartcafe.menu.MenuItem;
import com.smartcafe.order.Order;
import com.smartcafe.order.OrderQueue;
import com.smartcafe.payment.Member;
import com.smartcafe.payment.MemberRepository;
import com.smartcafe.payment.PaymentResult;
import com.smartcafe.payment.PaymentStrategy;
import com.smartcafe.persistence.DataStore;
import com.smartcafe.persistence.FileDataStore;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

/**
 * UI 와 도메인 객체 사이의 진입점(Facade).
 * 주문 생성 시 옵저버를 등록하고, 상태가 바뀌는 작업 후에는 저장소에 저장한다.
 */
public class KioskService {
    public static final String DEFAULT_ADMIN_PASSWORD = "1234";

    private final MenuBoard menuBoard;
    private final MemberRepository memberRepository;
    private final CouponRepository couponRepository;
    private final OrderQueue orderQueue = new OrderQueue();
    private final RewardManager rewardManager = new RewardManager();
    private final InventoryManager inventory = InventoryManager.getInstance();
    private final SalesManager sales = SalesManager.getInstance();
    private final String adminPassword;
    private final DataStore dataStore;

    public KioskService(MenuBoard menuBoard, MemberRepository memberRepository, CouponRepository couponRepository,
                        String adminPassword, DataStore dataStore) {
        this.menuBoard = menuBoard;
        this.memberRepository = memberRepository;
        this.couponRepository = couponRepository;
        this.adminPassword = adminPassword;
        this.dataStore = dataStore;
    }

    /** 저장하지 않는 메모리 전용 키오스크 (테스트용). */
    public static KioskService createDefault() {
        return new KioskService(MenuBoard.createDefault(), MemberRepository.createDefault(),
                CouponRepository.createDefault(), DEFAULT_ADMIN_PASSWORD, null);
    }

    /** dataDir 의 파일에서 상태를 불러오고, 변경될 때마다 저장하는 키오스크. */
    public static KioskService createPersistent(Path dataDir) {
        InventoryManager.getInstance().reset();
        SalesManager.getInstance().clear();
        KioskService service = new KioskService(MenuBoard.createDefault(), MemberRepository.createDefault(),
                CouponRepository.createDefault(), DEFAULT_ADMIN_PASSWORD, new FileDataStore(dataDir));
        service.dataStore.load(service);
        return service;
    }

    public Order newOrder() {
        Order order = new Order(orderQueue::issueNumber);
        order.addObserver(inventory);
        order.addObserver(sales);
        order.addObserver(rewardManager);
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

    /** 재고를 재확인한 뒤 결제한다. 결제 성공 시 옵저버가 재고 차감/매출 기록/적립/대기열 등록을 수행한다. */
    public PaymentResult checkout(Order order, PaymentStrategy strategy) {
        PaymentResult result;
        synchronized (inventory) {
            if (!inventory.canFulfill(order.getRequiredIngredients())) {
                return PaymentResult.failure(strategy.getMethodName(),
                        "결제 전 재고 확인 결과 일부 재료가 부족합니다. 장바구니를 확인해 주세요.");
            }
            result = order.checkout(strategy);
        }
        if (result.isSuccess()) {
            save();
        }
        return result;
    }

    /** 주문을 취소하고 환불한다. 성공 시 옵저버가 매출 취소/적립 회수/재고 복원을 수행한다. */
    public PaymentResult cancelOrder(Order order) {
        PaymentResult result = order.cancel();
        if (result.isSuccess()) {
            save();
        }
        return result;
    }

    public void restock(Ingredient ingredient, int quantity) {
        inventory.restock(ingredient, quantity);
        save();
    }

    public Optional<Member> findMember(String phone) {
        return memberRepository.findByPhone(phone);
    }

    /** 신규 회원을 0P 로 가입시킨다. 이미 있으면 기존 회원을 반환한다. */
    public Member registerMember(String phone, String name) {
        String digits = MemberRepository.normalize(phone);
        if (!digits.matches("01\\d{8,9}")) {
            throw new IllegalArgumentException("올바른 휴대전화 번호가 아닙니다: " + phone);
        }
        Optional<Member> existing = memberRepository.findByPhone(digits);
        if (existing.isPresent()) {
            return existing.get();
        }
        String formatted = digits.length() == 11
                ? digits.substring(0, 3) + "-" + digits.substring(3, 7) + "-" + digits.substring(7)
                : digits.substring(0, 3) + "-" + digits.substring(3, 6) + "-" + digits.substring(6);
        Member member = new Member(formatted, name.isBlank() ? "회원" : name.trim(), 0);
        memberRepository.register(member);
        save();
        return member;
    }

    public void save() {
        if (dataStore != null) {
            dataStore.save(this);
        }
    }

    public boolean verifyAdmin(String password) {
        return adminPassword.equals(password);
    }

    public MenuBoard getMenuBoard() { return menuBoard; }

    public MemberRepository getMemberRepository() { return memberRepository; }

    public CouponRepository getCouponRepository() { return couponRepository; }

    public OrderQueue getOrderQueue() { return orderQueue; }

    public InventoryManager getInventory() { return inventory; }

    public SalesManager getSales() { return sales; }
}
