package com.smartcafe.persistence;

import com.smartcafe.KioskService;

/** 키오스크 상태(재고/회원/쿠폰/매출/주문번호)를 불러오고 저장하는 저장소. */
public interface DataStore {
    void load(KioskService service);

    void save(KioskService service);
}
