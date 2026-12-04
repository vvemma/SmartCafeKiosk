package com.smartcafe;

import com.smartcafe.ui.ConsoleKiosk;

import java.nio.file.Path;

public class Main {
    /** 데이터 저장 위치: 첫 번째 인자 또는 ./data */
    public static void main(String[] args) {
        Path dataDir = Path.of(args.length > 0 ? args[0] : "data");
        KioskService service;
        try {
            service = KioskService.createPersistent(dataDir);
        } catch (IllegalStateException e) {
            System.err.println(e.getMessage());
            System.err.println("data 폴더를 백업/삭제한 뒤 다시 실행하면 기본값으로 시작합니다.");
            System.exit(1);
            return;
        }
        new ConsoleKiosk(service, System.in, System.out).run();
    }
}
