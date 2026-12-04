package com.smartcafe;

import com.smartcafe.ui.ConsoleKiosk;

public class Main {
    public static void main(String[] args) {
        new ConsoleKiosk(KioskService.createDefault(), System.in, System.out).run();
    }
}
