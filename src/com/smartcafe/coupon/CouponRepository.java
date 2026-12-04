package com.smartcafe.coupon;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class CouponRepository {
    private final Map<String, Coupon> coupons = new LinkedHashMap<>();

    public static CouponRepository createDefault() {
        CouponRepository repo = new CouponRepository();
        repo.register(new FixedAmountCoupon("WELCOME1000", 1000, 5000));
        repo.register(new PercentCoupon("SALE10", 10, 0));
        repo.register(new FixedAmountCoupon("VIP3000", 3000, 10000));
        return repo;
    }

    public static Coupon create(String type, String code, double value, double minOrderAmount) {
        switch (type) {
            case FixedAmountCoupon.TYPE: return new FixedAmountCoupon(code, value, minOrderAmount);
            case PercentCoupon.TYPE: return new PercentCoupon(code, value, minOrderAmount);
            default: throw new IllegalArgumentException("알 수 없는 쿠폰 유형: " + type);
        }
    }

    public void register(Coupon coupon) { coupons.put(coupon.getCode(), coupon); }

    public void clear() { coupons.clear(); }

    public Optional<Coupon> findByCode(String code) {
        return code == null ? Optional.empty() : Optional.ofNullable(coupons.get(code.trim().toUpperCase()));
    }

    public Collection<Coupon> findAll() { return Collections.unmodifiableCollection(coupons.values()); }
}
