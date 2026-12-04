package com.smartcafe.manager;

import com.smartcafe.order.Order;
import com.smartcafe.order.OrderObserver;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 매출 관리자 (Singleton + Observer).
 * 주문 확정 시 매출을 기록하고, 주문 취소 시 해당 매출을 환불 처리한다.
 */
public final class SalesManager implements OrderObserver {
    private static final SalesManager INSTANCE = new SalesManager();

    private final List<SalesRecord> records = new ArrayList<>();
    private final Map<Order, SalesRecord> recordsByOrder = new IdentityHashMap<>();

    private SalesManager() {}

    public static SalesManager getInstance() { return INSTANCE; }

    @Override
    public synchronized void onOrderConfirmed(Order order) {
        List<String> names = order.getItems().stream()
                .map(item -> item.getBaseItem().getName())
                .collect(Collectors.toList());
        SalesRecord record = new SalesRecord(order.getOrderNumber(), order.getPaymentResult().getAmount(),
                order.getDiscount(), order.getPaymentResult().getMethodName(), order.getOrderedAt(), names, false);
        records.add(record);
        recordsByOrder.put(order, record);
    }

    @Override
    public synchronized void onOrderCancelled(Order order) {
        SalesRecord record = recordsByOrder.get(order);
        if (record != null) {
            record.markRefunded();
        }
    }

    /** 정산 마감: 기록을 모두 지운다. */
    public synchronized void clear() {
        records.clear();
        recordsByOrder.clear();
    }

    /** 파일에서 불러온 과거 기록을 복원한다. */
    public synchronized void restore(List<SalesRecord> saved) {
        clear();
        records.addAll(saved);
    }

    public synchronized List<SalesRecord> getAllRecords() { return new ArrayList<>(records); }

    /** 오늘 기록 (환불 포함). */
    public synchronized List<SalesRecord> getTodayRecords() {
        LocalDate today = LocalDate.now();
        return records.stream().filter(r -> r.getSoldAt().toLocalDate().equals(today)).collect(Collectors.toList());
    }

    /** 오늘 유효 매출 (환불 제외). */
    private List<SalesRecord> getTodayValidRecords() {
        return getTodayRecords().stream().filter(r -> !r.isRefunded()).collect(Collectors.toList());
    }

    public double getTodayTotal() {
        return getTodayValidRecords().stream().mapToDouble(SalesRecord::getAmount).sum();
    }

    public int getTodayOrderCount() { return getTodayValidRecords().size(); }

    public double getTodayDiscountTotal() {
        return getTodayValidRecords().stream().mapToDouble(SalesRecord::getDiscount).sum();
    }

    public int getTodayRefundCount() {
        return (int) getTodayRecords().stream().filter(SalesRecord::isRefunded).count();
    }

    public double getTodayRefundTotal() {
        return getTodayRecords().stream().filter(SalesRecord::isRefunded).mapToDouble(SalesRecord::getAmount).sum();
    }

    /** 결제 수단별 매출액 (매출액 내림차순, 환불 제외). */
    public Map<String, Double> getTodaySalesByMethod() {
        Map<String, Double> byMethod = new LinkedHashMap<>();
        getTodayValidRecords().forEach(r -> byMethod.merge(r.getPaymentMethod(), r.getAmount(), Double::sum));
        return byMethod.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }

    /** 판매 수량 기준 인기 메뉴 Top N (동률이면 이름순, 환불 제외). */
    public List<Map.Entry<String, Integer>> getBestSellers(int topN) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        getTodayValidRecords().forEach(r -> r.getMenuNames().forEach(n -> counts.merge(n, 1, Integer::sum)));
        return counts.entrySet().stream()
                .sorted(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue).reversed()
                        .thenComparing(Map.Entry::getKey))
                .limit(topN)
                .map(e -> Map.entry(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }
}
