package com.smartcafe.ui;

import com.smartcafe.KioskService;
import com.smartcafe.coupon.Coupon;
import com.smartcafe.decorator.OptionDecorator;
import com.smartcafe.decorator.OptionType;
import com.smartcafe.manager.InventoryManager;
import com.smartcafe.manager.RewardManager;
import com.smartcafe.manager.SalesManager;
import com.smartcafe.menu.Beverage;
import com.smartcafe.menu.Category;
import com.smartcafe.menu.Ingredient;
import com.smartcafe.menu.MenuItem;
import com.smartcafe.menu.Size;
import com.smartcafe.menu.Temperature;
import com.smartcafe.order.Order;
import com.smartcafe.order.OrderLine;
import com.smartcafe.order.OrderStatus;
import com.smartcafe.payment.CardPayment;
import com.smartcafe.payment.CashPayment;
import com.smartcafe.payment.Member;
import com.smartcafe.payment.Money;
import com.smartcafe.payment.PaymentResult;
import com.smartcafe.payment.PaymentStrategy;
import com.smartcafe.payment.PointPayment;

import java.io.InputStream;
import java.io.PrintStream;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;
import java.util.Set;

/** 콘솔 기반 키오스크 화면 (고객 모드 / 관리자 모드). */
public class ConsoleKiosk {
    private static final String LINE = "==================================================";
    private static final String THIN = "--------------------------------------------------";
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MAX_LOGIN_ATTEMPTS = 3;

    private final KioskService service;
    private final ConsoleInput in;
    private final PrintStream out;

    public ConsoleKiosk(KioskService service, InputStream input, PrintStream out) {
        this.service = service;
        this.out = out;
        this.in = new ConsoleInput(new Scanner(input), out);
    }

    public void run() {
        try {
            mainLoop();
        } catch (ConsoleInput.EndOfInputException e) {
            out.println();
        } finally {
            service.save();
        }
        out.println("SmartCafe 키오스크를 종료합니다. 감사합니다!");
    }

    private void mainLoop() {
        while (true) {
            out.println();
            out.println(LINE);
            out.println("          ☕  SmartCafe Kiosk  ☕");
            out.println(LINE);
            out.println(" 1. 고객 모드 (주문하기)");
            out.println(" 2. 관리자 모드");
            out.println(" 0. 종료");
            int choice = in.readInt("선택 > ", 0, 2);
            if (choice == 0) return;
            if (choice == 1) customerMode();
            else adminMode();
        }
    }

    // ------------------------------------------------------------------ 고객 모드

    private void customerMode() {
        Order cart = service.newOrder();
        while (true) {
            out.println();
            out.println("[고객 모드]  장바구니: " + cart.getItems().size() + "개 / " + Money.format(cart.getSubtotal()));
            out.println(" 1. 메뉴 보기 / 담기");
            out.println(" 2. 장바구니 확인 / 삭제");
            out.println(" 3. 결제하기");
            out.println(" 0. 처음으로 (장바구니 비움)");
            int choice = in.readInt("선택 > ", 0, 3);
            switch (choice) {
                case 0:
                    return;
                case 1:
                    selectMenu(cart);
                    break;
                case 2:
                    manageCart(cart);
                    break;
                default:
                    if (pay(cart)) return;
            }
        }
    }

    private void selectMenu(Order cart) {
        Category[] categories = Category.values();
        out.println();
        out.println("[카테고리 선택]");
        for (int i = 0; i < categories.length; i++) {
            out.println(" " + (i + 1) + ". " + categories[i]);
        }
        out.println(" 0. 뒤로");
        int c = in.readInt("선택 > ", 0, categories.length);
        if (c == 0) return;

        List<MenuItem> items = service.getMenuBoard().getByCategory(categories[c - 1]);
        while (true) {
            out.println();
            out.println("[" + categories[c - 1] + " 메뉴]");
            for (int i = 0; i < items.size(); i++) {
                MenuItem item = items.get(i);
                String soldOut = service.isSoldOut(item) ? "  [품절]" : "";
                out.printf(" %d. %-12s %8s%s%n", i + 1, item.getName(), Money.format(item.getCost()), soldOut);
            }
            out.println(" 0. 뒤로");
            int m = in.readInt("메뉴 선택 > ", 0, items.size());
            if (m == 0) return;
            MenuItem selected = items.get(m - 1);
            if (service.isSoldOut(selected)) {
                out.println("  ! 죄송합니다. '" + selected.getName() + "'은(는) 품절입니다. 다른 메뉴를 선택해 주세요.");
                continue;
            }
            if (customizeAndAdd(cart, selected)) return;
        }
    }

    /** @return 장바구니에 담았으면 true */
    private boolean customizeAndAdd(Order cart, MenuItem selected) {
        MenuItem item = selected;
        if (selected instanceof Beverage) {
            int t = in.readInt(" 온도 선택 (1. HOT  2. ICE) > ", 1, 2);
            int s = in.readInt(" 사이즈 선택 (1. Regular  2. Large +" + Money.format(Size.LARGE.getExtraPrice()) + ") > ", 1, 2);
            item = ((Beverage) selected).withOptions(t == 1 ? Temperature.HOT : Temperature.ICE,
                    s == 1 ? Size.REGULAR : Size.LARGE);
            item = chooseOptions(item);
        }
        int qty = in.readInt(" 수량 (1~10) > ", 1, 10);
        if (!service.canAddToOrder(cart, item, qty)) {
            out.println("  ! 재고가 부족하여 담을 수 없습니다. (품절 또는 수량 초과) 다른 메뉴나 옵션을 선택해 주세요.");
            return false;
        }
        cart.addItem(item, qty);
        out.println("  ✔ 장바구니에 담았습니다: " + item.getDescription() + " x" + qty
                + " = " + Money.format(item.getCost() * qty));
        return true;
    }

    private MenuItem chooseOptions(MenuItem item) {
        Set<OptionType> applied = EnumSet.noneOf(OptionType.class);
        while (true) {
            List<OptionType> available = new ArrayList<>();
            for (OptionType option : OptionType.values()) {
                boolean blocked = !option.isStackable() && applied.contains(option);
                if (!blocked && option.isApplicableTo(item)) {
                    available.add(option);
                }
            }
            if (available.isEmpty()) return item;
            out.println();
            out.println(" 현재: " + item.getDescription() + " = " + Money.format(item.getCost()));
            out.println(" [추가 옵션]");
            for (int i = 0; i < available.size(); i++) {
                OptionType o = available.get(i);
                out.println("  " + (i + 1) + ". " + o.getLabel() + " (+" + Money.format(o.getPrice()) + ")");
            }
            out.println("  0. 옵션 선택 완료");
            int choice = in.readInt(" 옵션 선택 > ", 0, available.size());
            if (choice == 0) return item;
            OptionType option = available.get(choice - 1);
            item = option.apply(item);
            applied.add(option);
        }
    }

    private void manageCart(Order cart) {
        while (true) {
            out.println();
            printCart(cart);
            if (cart.isEmpty()) return;
            out.println(" 삭제할 항목 번호를 입력하세요. (0: 뒤로)");
            int idx = in.readInt("선택 > ", 0, cart.getLines().size());
            if (idx == 0) return;
            cart.removeLine(idx - 1);
            out.println("  ✔ 삭제했습니다.");
        }
    }

    private void printCart(Order cart) {
        out.println("[장바구니]");
        if (cart.isEmpty()) {
            out.println(" (비어 있음)");
            return;
        }
        List<OrderLine> lines = cart.getLines();
        for (int i = 0; i < lines.size(); i++) {
            OrderLine line = lines.get(i);
            out.printf(" %d. %s x%d  %s%n", i + 1, line.getItem().getDescription(), line.getQuantity(),
                    Money.format(line.getSubtotal()));
        }
        out.println(THIN);
        out.println(" 합계: " + Money.format(cart.getSubtotal()));
        if (cart.getCoupon() != null) {
            out.println(" 쿠폰: " + cart.getCoupon().getCode() + " (" + cart.getCoupon().getBenefitLabel()
                    + ")  -" + Money.format(cart.getDiscount()));
            out.println(" 결제 금액: " + Money.format(cart.getTotal()));
        }
    }

    /** @return 결제가 완료되어 고객 모드를 종료해야 하면 true */
    private boolean pay(Order cart) {
        out.println();
        if (cart.isEmpty()) {
            out.println("  ! 장바구니가 비어 있습니다.");
            return false;
        }
        cart.removeCoupon();
        cart.setMember(null);
        printCart(cart);
        applyCoupon(cart);
        out.println();
        out.println("[결제 수단 선택]  결제 금액: " + Money.format(cart.getTotal()));
        out.println(" 1. 신용카드");
        out.println(" 2. 현금");
        out.println(" 3. 포인트 (회원)");
        out.println(" 0. 취소");
        int choice = in.readInt("선택 > ", 0, 3);
        if (choice == 0) return false;

        PaymentStrategy strategy;
        switch (choice) {
            case 1:
                chooseRewardMember(cart);
                String cardNo = in.readLine(" 카드 번호 16자리 (예: 1234-5678-9012-3456) > ");
                int months = 0;
                if (cart.getTotal() >= CardPayment.MIN_INSTALLMENT_AMOUNT) {
                    months = in.readInt(" 할부 개월 (0: 일시불, 2~12) > ", 0, CardPayment.MAX_INSTALLMENT_MONTHS);
                } else {
                    out.println(" (5만원 미만 결제는 일시불로 처리됩니다)");
                }
                strategy = new CardPayment(cardNo, months);
                break;
            case 2:
                chooseRewardMember(cart);
                int cash = in.readInt(" 투입 금액 > ", 0, 10_000_000);
                strategy = new CashPayment(cash);
                break;
            default:
                String phone = in.readLine(" 회원 전화번호 > ");
                Optional<Member> member = service.findMember(phone);
                member.ifPresent(m -> {
                    out.println(" " + m.getName() + "님, 보유 포인트: " + m.getPoints() + "P");
                    cart.setMember(m);
                });
                strategy = new PointPayment(service.getMemberRepository(), phone);
        }

        out.println(" 결제 처리 중...");
        PaymentResult result = service.checkout(cart, strategy);
        if (!result.isSuccess()) {
            out.println("  ✘ 결제 실패: " + result.getMessage());
            out.println("    다른 결제 수단을 선택하거나 다시 시도해 주세요.");
            return false;
        }
        out.println("  ✔ " + result.getMessage());
        printReceipt(cart);
        in.readLine("Enter 를 누르면 처음 화면으로 돌아갑니다...");
        return true;
    }

    private void applyCoupon(Order cart) {
        while (true) {
            String code = in.readLine(" 쿠폰 코드 (Enter: 사용 안 함) > ");
            if (code.isEmpty()) return;
            Optional<Coupon> coupon = service.getCouponRepository().findByCode(code);
            if (coupon.isEmpty()) {
                out.println("  ! 존재하지 않는 쿠폰입니다.");
                continue;
            }
            try {
                cart.applyCoupon(coupon.get());
                out.println("  ✔ " + coupon.get().getCode() + " 적용: -" + Money.format(cart.getDiscount())
                        + " → 결제 금액 " + Money.format(cart.getTotal()));
                return;
            } catch (IllegalStateException e) {
                out.println("  ! 쿠폰을 사용할 수 없습니다: " + e.getMessage());
            }
        }
    }

    /** 카드/현금 결제 시 포인트 적립 회원을 선택한다. 없는 번호면 즉석 가입을 안내한다. */
    private void chooseRewardMember(Order cart) {
        String phone = in.readLine(" 포인트 적립 전화번호 (Enter: 적립 안 함) > ");
        if (phone.isEmpty()) return;
        Optional<Member> member = service.findMember(phone);
        if (member.isEmpty()) {
            if (!in.readYesNo(" 등록되지 않은 번호입니다. 회원 가입 후 적립하시겠습니까?")) return;
            String name = in.readLine(" 이름 > ");
            try {
                member = Optional.of(service.registerMember(phone, name));
                out.println("  ✔ 회원 가입 완료: " + member.get().getName() + " (" + member.get().getPhone() + ")");
            } catch (IllegalArgumentException e) {
                out.println("  ! " + e.getMessage() + " 적립 없이 진행합니다.");
                return;
            }
        }
        cart.setMember(member.get());
        out.println("  ✔ " + member.get().getName() + "님께 결제 금액의 "
                + (int) (RewardManager.REWARD_RATE * 100) + "%가 적립됩니다.");
    }

    private void printReceipt(Order order) {
        PaymentResult result = order.getPaymentResult();
        out.println();
        out.println(LINE);
        out.println("                 SmartCafe 영수증");
        out.println(LINE);
        out.println(" 주문 일시 : " + order.getOrderedAt().format(TIME_FORMAT));
        out.println(" 대기 번호 : " + order.getDisplayNumber());
        out.println(THIN);
        for (OrderLine line : order.getLines()) {
            MenuItem item = line.getItem();
            out.printf(" %s x%d%n", item.getBaseItem().getDescription(), line.getQuantity());
            out.printf("     기본 %s%n", Money.format(item.getBaseItem().getCost()));
            for (OptionDecorator option : optionsOf(item)) {
                out.printf("     + %s %s%n", option.getOptionLabel(), Money.format(option.getOptionPrice()));
            }
            out.printf("     소계 %s%n", Money.format(line.getSubtotal()));
        }
        out.println(THIN);
        out.println(" 상품 합계 : " + Money.format(order.getSubtotal()));
        if (order.getCoupon() != null) {
            out.println(" 쿠폰 할인 : -" + Money.format(order.getDiscount()) + " (" + order.getCoupon().getCode() + ")");
        }
        out.println(" 결제 금액 : " + Money.format(order.getTotal()));
        out.println(" 결제 수단 : " + result.getMethodName());
        for (String detail : result.getDetails()) {
            out.println("   " + detail);
        }
        if (order.getMember() != null) {
            out.println(" 포인트 적립 : " + order.getMember().getName() + "님 +" + order.getEarnedPoints()
                    + "P (잔여 " + order.getMember().getPoints() + "P)");
        }
        out.println(LINE);
        out.println("  주문번호 " + order.getDisplayNumber() + "번 — 음료가 준비되면 호출해 드립니다.");
        out.println(LINE);
    }

    /** 데코레이터 체인을 바깥→안쪽으로 따라가며 옵션을 적용 순서대로 수집한다. */
    private List<OptionDecorator> optionsOf(MenuItem item) {
        List<OptionDecorator> options = new ArrayList<>();
        MenuItem current = item;
        while (current instanceof OptionDecorator) {
            OptionDecorator decorator = (OptionDecorator) current;
            options.add(0, decorator);
            current = decorator.getWrapped();
        }
        return options;
    }

    // ------------------------------------------------------------------ 관리자 모드

    private void adminMode() {
        out.println();
        out.println("[관리자 로그인]");
        boolean authenticated = false;
        for (int attempt = 1; attempt <= MAX_LOGIN_ATTEMPTS && !authenticated; attempt++) {
            authenticated = service.verifyAdmin(in.readLine(" 비밀번호 > "));
            if (!authenticated) {
                out.println("  ! 비밀번호가 올바르지 않습니다. (" + attempt + "/" + MAX_LOGIN_ATTEMPTS + ")");
            }
        }
        if (!authenticated) {
            out.println("  ! 로그인 시도 횟수를 초과했습니다. 처음 화면으로 돌아갑니다.");
            return;
        }
        while (true) {
            out.println();
            out.println("[관리자 모드]");
            out.println(" 1. 재고 현황");
            out.println(" 2. 재고 입고(충전)");
            out.println(" 3. 주문 상태 관리");
            out.println(" 4. 매출 정산");
            out.println(" 5. 회원 / 쿠폰 현황");
            out.println(" 0. 로그아웃");
            int choice = in.readInt("선택 > ", 0, 5);
            switch (choice) {
                case 0: return;
                case 1: showInventory(); break;
                case 2: restock(); break;
                case 3: manageOrders(); break;
                case 4: showSalesReport(); break;
                default: showMembersAndCoupons();
            }
        }
    }

    private void showInventory() {
        InventoryManager inventory = service.getInventory();
        out.println();
        out.println("[재고 현황]");
        Ingredient[] ingredients = Ingredient.values();
        for (int i = 0; i < ingredients.length; i++) {
            Ingredient ing = ingredients[i];
            int qty = inventory.getStock(ing);
            String warn = qty == 0 ? "  [소진]" : qty <= InventoryManager.LOW_STOCK_THRESHOLD ? "  [부족]" : "";
            out.printf(" %2d. %-8s %4d %s%s%n", i + 1, ing.getDisplayName(), qty, ing.getUnit(), warn);
        }
        List<String> soldOut = new ArrayList<>();
        for (MenuItem item : service.getMenuBoard().getAll()) {
            if (service.isSoldOut(item)) soldOut.add(item.getName());
        }
        out.println(THIN);
        out.println(" 품절 메뉴: " + (soldOut.isEmpty() ? "없음" : String.join(", ", soldOut)));
    }

    private void restock() {
        showInventory();
        Ingredient[] ingredients = Ingredient.values();
        int idx = in.readInt("입고할 재료 번호 (0: 취소) > ", 0, ingredients.length);
        if (idx == 0) return;
        int qty = in.readInt("입고 수량 > ", 1, 10_000);
        Ingredient ing = ingredients[idx - 1];
        service.restock(ing, qty);
        out.println("  ✔ " + ing.getDisplayName() + " " + qty + ing.getUnit() + " 입고 완료 (현재 "
                + service.getInventory().getStock(ing) + ing.getUnit() + ")");
    }

    private void manageOrders() {
        while (true) {
            List<Order> active = service.getOrderQueue().getActiveOrders();
            out.println();
            out.println("[주문 대기열]  진행 중 " + active.size() + "건");
            if (active.isEmpty()) {
                out.println(" (처리할 주문이 없습니다)");
                return;
            }
            for (Order order : active) {
                out.printf(" #%s  [%s]  %s  %s%n", order.getDisplayNumber(), order.getStatus().getLabel(),
                        Money.format(order.getTotal()), order.getOrderedAt().format(TIME_FORMAT));
                for (OrderLine line : order.getLines()) {
                    out.println("        - " + line.getItem().getDescription() + " x" + line.getQuantity());
                }
            }
            int number = in.readInt("처리할 주문번호 (0: 뒤로) > ", 0, Integer.MAX_VALUE);
            if (number == 0) return;
            Optional<Order> found = service.getOrderQueue().findByNumber(number);
            if (found.isEmpty() || !found.get().getStatus().isActive()) {
                out.println("  ! 진행 중인 주문 중 해당 번호가 없습니다.");
                continue;
            }
            Order order = found.get();
            OrderStatus before = order.getStatus();
            out.println(" 1. 다음 단계로 변경 (" + before + " → " + before.next() + ")");
            if (before.isCancellable()) {
                out.println(" 2. 주문 취소 / 환불"
                        + (before == OrderStatus.WAITING ? " (재고 복원)" : " (제조 중: 재고 복원 안 함)"));
            }
            out.println(" 0. 뒤로");
            int action = in.readInt("선택 > ", 0, before.isCancellable() ? 2 : 1);
            if (action == 0) continue;
            if (action == 2) {
                cancelOrder(order);
                continue;
            }
            order.advanceStatus();
            out.println("  ✔ #" + order.getDisplayNumber() + " " + before + " → " + order.getStatus());
            if (order.getStatus() == OrderStatus.READY_FOR_PICKUP) {
                out.println("  🔔 [호출] " + order.getDisplayNumber() + "번 고객님, 주문하신 메뉴가 준비되었습니다!");
            }
        }
    }

    private void cancelOrder(Order order) {
        if (!in.readYesNo(" #" + order.getDisplayNumber() + " 주문(" + Money.format(order.getTotal())
                + ")을 취소하고 환불하시겠습니까?")) {
            return;
        }
        PaymentResult refund = service.cancelOrder(order);
        if (!refund.isSuccess()) {
            out.println("  ✘ 환불 실패: " + refund.getMessage());
            return;
        }
        out.println("  ✔ #" + order.getDisplayNumber() + " 취소 완료 — " + refund.getMessage());
        for (String detail : refund.getDetails()) {
            out.println("     " + detail);
        }
        if (order.getCoupon() != null) {
            out.println("     쿠폰 " + order.getCoupon().getCode() + " 복원");
        }
        if (order.getMember() != null && order.getEarnedPoints() > 0) {
            out.println("     적립 포인트 회수: " + order.getMember().getName() + "님 (잔여 "
                    + order.getMember().getPoints() + "P)");
        }
        if (order.getCancelledFrom() == OrderStatus.WAITING) {
            out.println("     사용 예정이던 재료를 재고로 복원했습니다.");
        }
    }

    private void showMembersAndCoupons() {
        out.println();
        out.println("[회원 현황]");
        for (Member m : service.getMemberRepository().findAll()) {
            out.printf(" %-14s %-6s %,8dP%n", m.getPhone(), m.getName(), m.getPoints());
        }
        out.println(THIN);
        out.println("[쿠폰 현황]");
        for (Coupon c : service.getCouponRepository().findAll()) {
            String min = c.getMinOrderAmount() > 0 ? " (최소 " + Money.format(c.getMinOrderAmount()) + ")" : "";
            out.printf(" %-12s %s%s  [%s]%n", c.getCode(), c.getBenefitLabel(), min, c.isUsed() ? "사용됨" : "사용 가능");
        }
    }

    private void showSalesReport() {
        SalesManager sales = service.getSales();
        double total = sales.getTodayTotal();
        out.println();
        out.println(LINE);
        out.println("               금일 매출 정산 리포트");
        out.println(LINE);
        out.println(" 총 주문 건수 : " + sales.getTodayOrderCount() + "건");
        out.println(" 총 매출액    : " + Money.format(total));
        out.println(" 쿠폰 할인액  : " + Money.format(sales.getTodayDiscountTotal()));
        out.println(" 취소/환불    : " + sales.getTodayRefundCount() + "건 (" + Money.format(sales.getTodayRefundTotal()) + ", 매출에서 제외)");
        out.println(THIN);
        out.println(" [결제 수단별 매출]");
        Map<String, Double> byMethod = sales.getTodaySalesByMethod();
        if (byMethod.isEmpty()) out.println("  (매출 없음)");
        byMethod.forEach((method, amount) -> out.printf("  %-6s %10s  (%5.1f%%)  %s%n", method,
                Money.format(amount), total == 0 ? 0 : amount * 100 / total, bar(amount, total)));
        out.println(THIN);
        out.println(" [인기 메뉴 Best 3]");
        List<Map.Entry<String, Integer>> best = sales.getBestSellers(3);
        if (best.isEmpty()) out.println("  (판매 내역 없음)");
        for (int i = 0; i < best.size(); i++) {
            out.printf("  %d위. %s - %d개%n", i + 1, best.get(i).getKey(), best.get(i).getValue());
        }
        out.println(LINE);
    }

    private static String bar(double value, double total) {
        int len = total == 0 ? 0 : (int) Math.round(value * 20 / total);
        return "█".repeat(len);
    }
}
