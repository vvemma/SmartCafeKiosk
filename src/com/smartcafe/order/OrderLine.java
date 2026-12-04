package com.smartcafe.order;

import com.smartcafe.menu.MenuItem;

/** 영수증/장바구니 표시용: 동일한 구성(설명)의 메뉴를 묶은 한 줄. */
public final class OrderLine {
    private final MenuItem item;
    private final int quantity;

    public OrderLine(MenuItem item, int quantity) {
        this.item = item;
        this.quantity = quantity;
    }

    public MenuItem getItem() { return item; }

    public int getQuantity() { return quantity; }

    public double getSubtotal() { return item.getCost() * quantity; }
}
