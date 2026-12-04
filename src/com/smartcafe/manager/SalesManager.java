package com.smartcafe.manager;

import com.smartcafe.order.Order;
import com.smartcafe.order.OrderObserver;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 매출 관리자 (Singleton + Observer). 주문 확정 시 매출을 기록하고 정산 통계를 제공한다. */
public final class SalesManager implements OrderObserver {
    private static final SalesManager INSTANCE = new SalesManager();

    private final List<SalesRecord> records = new ArrayList<>();

    private SalesManager() {}

    public static SalesManager getInstance() { return INSTANCE; }

    @Override
    public synchronized void onOrderConfirmed(Order order) {
        List<String> names = order.getItems().stream()
                .map(item -> item.getBaseItem().getName())
                .collect(Collectors.toList());
        records.add(new SalesRecord(order.getOrderNumber(), order.getPaymentResult().getAmount(),
                order.getPaymentResult().getMethodName(), order.getOrderedAt(), names));
    }

    /** 정산 마감: 기록을 모두 지운다. */
    public synchronized void clear() { records.clear(); }

    public synchronized List<SalesRecord> getTodayRecords() {
        LocalDate today = LocalDate.now();
        return records.stream().filter(r -> r.getSoldAt().toLocalDate().equals(today)).collect(Collectors.toList());
    }

    public double getTodayTotal() {
        return getTodayRecords().stream().mapToDouble(SalesRecord::getAmount).sum();
    }

    public int getTodayOrderCount() { return getTodayRecords().size(); }

    /** 결제 수단별 매출액 (매출액 내림차순). */
    public Map<String, Double> getTodaySalesByMethod() {
        Map<String, Double> byMethod = new LinkedHashMap<>();
        getTodayRecords().forEach(r -> byMethod.merge(r.getPaymentMethod(), r.getAmount(), Double::sum));
        return byMethod.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }

    /** 판매 수량 기준 인기 메뉴 Top N (동률이면 이름순). */
    public List<Map.Entry<String, Integer>> getBestSellers(int topN) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        getTodayRecords().forEach(r -> r.getMenuNames().forEach(n -> counts.merge(n, 1, Integer::sum)));
        return counts.entrySet().stream()
                .sorted(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue).reversed()
                        .thenComparing(Map.Entry::getKey))
                .limit(topN)
                .map(e -> Map.entry(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }

}
