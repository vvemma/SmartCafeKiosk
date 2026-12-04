package com.smartcafe;

import com.smartcafe.decorator.OptionType;
import com.smartcafe.decorator.ShotDecorator;
import com.smartcafe.decorator.SoyMilkDecorator;
import com.smartcafe.decorator.SyrupDecorator;
import com.smartcafe.decorator.WhipCreamDecorator;
import com.smartcafe.manager.InventoryManager;
import com.smartcafe.manager.SalesManager;
import com.smartcafe.menu.Beverage;
import com.smartcafe.menu.Ingredient;
import com.smartcafe.menu.MenuItem;
import com.smartcafe.menu.Size;
import com.smartcafe.menu.Temperature;
import com.smartcafe.order.Order;
import com.smartcafe.order.OrderStatus;
import com.smartcafe.payment.CardPayment;
import com.smartcafe.payment.CashPayment;
import com.smartcafe.payment.PaymentResult;
import com.smartcafe.payment.PointPayment;
import com.smartcafe.ui.ConsoleKiosk;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** 외부 라이브러리 없이 실행 가능한 간단한 테스트 러너. */
public class SmartCafeTests {
    private static int passed;
    private static final List<String> failures = new ArrayList<>();

    public static void main(String[] args) {
        run("decorator extends price, description and ingredients", SmartCafeTests::decoratorChain);
        run("soy milk replaces milk and can't be applied twice", SmartCafeTests::soyMilk);
        run("shot option only applies to coffee", SmartCafeTests::optionApplicability);
        run("cash payment computes change / rejects shortage", SmartCafeTests::cashPayment);
        run("card payment validates number and installment rule", SmartCafeTests::cardPayment);
        run("point payment deducts and rewards 5%", SmartCafeTests::pointPayment);
        run("checkout notifies inventory, sales and queue", SmartCafeTests::checkoutNotifiesObservers);
        run("failed payment changes nothing", SmartCafeTests::failedPaymentNoSideEffects);
        run("stock shortage -> sold out and cart limit", SmartCafeTests::soldOut);
        run("order status flow", SmartCafeTests::statusFlow);
        run("sales report by method and best sellers", SmartCafeTests::salesReport);
        run("console end-to-end scenario", SmartCafeTests::consoleScenario);

        System.out.println();
        System.out.println(passed + " passed, " + failures.size() + " failed");
        failures.forEach(f -> System.out.println("  FAILED: " + f));
        if (!failures.isEmpty()) System.exit(1);
    }

    // ------------------------------------------------------------------ tests

    static void decoratorChain() {
        KioskService s = fresh();
        Beverage americano = beverage(s, "아메리카노", Temperature.ICE, Size.LARGE);
        MenuItem item = new SyrupDecorator(new ShotDecorator(americano));
        assertEq(5500.0, item.getCost(), "4000 + 500(L) + 500(shot) + 500(syrup)");
        assertEq("아메리카노(ICE/Large) + 샷 추가 + 바닐라 시럽 추가", item.getDescription(), "description");
        assertEq(3, item.getIngredients().get(Ingredient.COFFEE_BEAN), "beans");
        assertEq(1, item.getIngredients().get(Ingredient.ICE), "ice");
        assertEq(1, item.getIngredients().get(Ingredient.VANILLA_SYRUP), "syrup");
        assertTrue(item.getBaseItem() == americano, "base item");
        assertEq(6200.0, new WhipCreamDecorator(item).getCost(), "whip +700");
    }

    static void soyMilk() {
        KioskService s = fresh();
        MenuItem latte = new SoyMilkDecorator(beverage(s, "카페라떼", Temperature.HOT, Size.REGULAR));
        assertTrue(!latte.getIngredients().containsKey(Ingredient.MILK), "milk removed");
        assertEq(1, latte.getIngredients().get(Ingredient.SOY_MILK), "soy milk added");
        assertTrue(!OptionType.SOY_MILK.isApplicableTo(latte), "soy not applicable twice");
        assertTrue(!OptionType.SOY_MILK.isApplicableTo(beverage(s, "아메리카노", Temperature.HOT, Size.REGULAR)),
                "soy not applicable without milk");
    }

    static void optionApplicability() {
        KioskService s = fresh();
        assertTrue(!OptionType.EXTRA_SHOT.isApplicableTo(beverage(s, "초코라떼", Temperature.HOT, Size.REGULAR)), "no shot on non-coffee");
        MenuItem cake = byName(s, "뉴욕 치즈케이크");
        for (OptionType o : OptionType.values()) assertTrue(!o.isApplicableTo(cake), "no option on dessert: " + o);
    }

    static void cashPayment() {
        CashPayment cash = new CashPayment(10000);
        PaymentResult r = cash.pay(6500);
        assertTrue(r.isSuccess(), "success");
        assertEq(3500.0, cash.getChange(), "change");
        assertTrue(!new CashPayment(1000).pay(6500).isSuccess(), "shortage fails");
    }

    static void cardPayment() {
        assertTrue(new CardPayment("1234-5678-9012-3456", 0).pay(4000).isSuccess(), "valid card");
        assertTrue(!new CardPayment("1234", 0).pay(4000).isSuccess(), "invalid number");
        assertTrue(!new CardPayment("1234567890123456", 3).pay(4000).isSuccess(), "installment under 50000");
        assertTrue(new CardPayment("1234567890123456", 3).pay(60000).isSuccess(), "installment over 50000");
        assertTrue(!new CardPayment("1234567890123456", 1).pay(60000).isSuccess(), "1 month invalid");
    }

    static void pointPayment() {
        KioskService s = fresh();
        var repo = s.getMemberRepository();
        PaymentResult r = new PointPayment(repo, "01012345678").pay(4000);
        assertTrue(r.isSuccess(), "success");
        assertEq(20000 - 4000 + 200, repo.findByPhone("010-1234-5678").get().getPoints(), "balance");
        assertTrue(!new PointPayment(repo, "010-9876-5432").pay(4000).isSuccess(), "insufficient points");
        assertEq(3000, repo.findByPhone("010-9876-5432").get().getPoints(), "unchanged on failure");
        assertTrue(!new PointPayment(repo, "010-0000-0000").pay(100).isSuccess(), "unknown member");
    }

    static void checkoutNotifiesObservers() {
        KioskService s = fresh();
        Order order = s.newOrder();
        order.addItem(new ShotDecorator(beverage(s, "카페라떼", Temperature.ICE, Size.REGULAR)), 2);
        order.addItem(byName(s, "마카롱"), 1);
        PaymentResult r = s.checkout(order, new CashPayment(20000));
        assertTrue(r.isSuccess(), "paid");
        assertEq(OrderStatus.WAITING, order.getStatus(), "status");
        assertTrue(order.getOrderNumber() > 0, "number issued");
        InventoryManager inv = s.getInventory();
        assertEq(100 - 6, inv.getStock(Ingredient.COFFEE_BEAN), "beans");
        assertEq(30 - 2, inv.getStock(Ingredient.MILK), "milk");
        assertEq(50 - 2, inv.getStock(Ingredient.ICE), "ice");
        assertEq(60 - 2, inv.getStock(Ingredient.CUP), "cups");
        assertEq(12 - 1, inv.getStock(Ingredient.MACARON), "macaron");
        assertEq(2 * 5000 + 2500.0, s.getSales().getTodayTotal(), "sales");
        assertEq(1, s.getOrderQueue().getActiveOrders().size(), "queued");
        expectThrows(() -> order.addItem(byName(s, "마카롱"), 1), "locked after payment");
    }

    static void failedPaymentNoSideEffects() {
        KioskService s = fresh();
        Order order = s.newOrder();
        order.addItem(byName(s, "마카롱"), 1);
        assertTrue(!s.checkout(order, new CashPayment(100)).isSuccess(), "fails");
        assertEq(OrderStatus.PENDING_PAYMENT, order.getStatus(), "still pending");
        assertEq(12, s.getInventory().getStock(Ingredient.MACARON), "no deduction");
        assertEq(0, s.getSales().getTodayOrderCount(), "no sales");
        assertEq(0, s.getOrderQueue().getAllOrders().size(), "not queued");
    }

    static void soldOut() {
        KioskService s = fresh();
        MenuItem cake = byName(s, "뉴욕 치즈케이크");
        Order order = s.newOrder();
        assertTrue(s.canAddToOrder(order, cake, 5), "5 available");
        assertTrue(!s.canAddToOrder(order, cake, 6), "6 not available");
        order.addItem(cake, 4);
        assertTrue(!s.canAddToOrder(order, cake, 2), "cart counted");
        assertTrue(s.checkout(order, new CashPayment(50000)).isSuccess(), "paid");
        assertTrue(!s.isSoldOut(cake), "1 left");
        Order second = s.newOrder();
        second.addItem(cake, 1);
        assertTrue(s.checkout(second, new CashPayment(50000)).isSuccess(), "paid");
        assertTrue(s.isSoldOut(cake), "sold out at 0");
        s.getInventory().restock(Ingredient.CHEESECAKE, 3);
        assertTrue(!s.isSoldOut(cake), "restocked");

        s.getInventory().setStock(Ingredient.MILK, 0);
        assertTrue(s.isSoldOut(byName(s, "카페라떼")), "latte sold out without milk");
        assertTrue(!s.isSoldOut(byName(s, "아메리카노")), "americano still available");
    }

    static void statusFlow() {
        KioskService s = fresh();
        Order order = s.newOrder();
        order.addItem(byName(s, "마카롱"), 1);
        s.checkout(order, new CashPayment(2500));
        order.advanceStatus();
        assertEq(OrderStatus.PREPARING, order.getStatus(), "preparing");
        order.advanceStatus();
        assertEq(OrderStatus.READY_FOR_PICKUP, order.getStatus(), "ready");
        order.advanceStatus();
        assertEq(OrderStatus.COMPLETED, order.getStatus(), "completed");
        assertEq(0, s.getOrderQueue().getActiveOrders().size(), "no active orders");
        expectThrows(order::advanceStatus, "cannot advance completed");
    }

    static void salesReport() {
        KioskService s = fresh();
        Order a = s.newOrder();
        a.addItem(beverage(s, "아메리카노", Temperature.HOT, Size.REGULAR), 3);
        s.checkout(a, new CardPayment("1234567890123456", 0));
        Order b = s.newOrder();
        b.addItem(new ShotDecorator(beverage(s, "아메리카노", Temperature.ICE, Size.LARGE)), 1);
        b.addItem(byName(s, "마카롱"), 2);
        s.checkout(b, new CashPayment(20000));
        SalesManager sales = s.getSales();
        assertEq(12000 + 5000 + 5000.0, sales.getTodayTotal(), "total");
        assertEq(12000.0, sales.getTodaySalesByMethod().get("신용카드"), "card");
        assertEq(10000.0, sales.getTodaySalesByMethod().get("현금"), "cash");
        assertEq("아메리카노", sales.getBestSellers(1).get(0).getKey(), "best seller groups decorated items");
        assertEq(4, sales.getBestSellers(1).get(0).getValue(), "best seller count");
    }

    static void consoleScenario() {
        KioskService s = fresh();
        String script = String.join("\n",
                "1",            // customer mode
                "1", "1", "1",  // menu -> coffee -> americano
                "2", "2",       // ICE, Large
                "1", "2", "0",  // + shot, + syrup, done
                "2",            // qty 2
                "3", "2", "20000", "", // pay cash 20000, enter
                "2", "0000", "1234",   // admin: wrong pw, then correct
                "3", "1", "0",         // advance order #1 to PREPARING
                "4", "0",              // sales report, logout
                "0") + "\n";
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        new ConsoleKiosk(s, new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(buf, true, StandardCharsets.UTF_8)).run();
        String output = buf.toString(StandardCharsets.UTF_8);
        assertContains(output, "아메리카노(ICE/Large) + 샷 추가 + 바닐라 시럽 추가 x2");
        assertContains(output, "거스름돈: 9,000원");
        assertContains(output, "비밀번호가 올바르지 않습니다");
        assertContains(output, "#001 WAITING → PREPARING");
        assertContains(output, "총 매출액    : 11,000원");
        assertContains(output, "1위. 아메리카노 - 2개");
    }

    // ------------------------------------------------------------------ helpers

    private static KioskService fresh() {
        InventoryManager.getInstance().reset();
        SalesManager.getInstance().clear();
        return KioskService.createDefault();
    }

    private static MenuItem byName(KioskService s, String name) {
        return s.getMenuBoard().getAll().stream().filter(i -> i.getName().equals(name)).findFirst().orElseThrow();
    }

    private static Beverage beverage(KioskService s, String name, Temperature t, Size size) {
        return ((Beverage) byName(s, name)).withOptions(t, size);
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  ✔ " + name);
        } catch (Throwable e) {
            failures.add(name + " -> " + e);
            System.out.println("  ✘ " + name + " -> " + e.getMessage());
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static void assertEq(Object expected, Object actual, String msg) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(msg + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void assertContains(String text, String part) {
        assertTrue(text.contains(part), "output should contain: " + part);
    }

    private static void expectThrows(Runnable r, String msg) {
        try {
            r.run();
        } catch (RuntimeException expected) {
            return;
        }
        throw new AssertionError("expected exception: " + msg);
    }
}
