package com.smartcafe.persistence;

import com.smartcafe.KioskService;
import com.smartcafe.coupon.Coupon;
import com.smartcafe.coupon.CouponRepository;
import com.smartcafe.manager.InventoryManager;
import com.smartcafe.manager.SalesRecord;
import com.smartcafe.menu.Ingredient;
import com.smartcafe.payment.Member;
import com.smartcafe.payment.MemberRepository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * data 디렉터리에 탭 구분 텍스트 파일(UTF-8)로 상태를 저장한다.
 * 파일이 없으면 기본값을 유지하므로 첫 실행 시에는 기본 재고/회원/쿠폰으로 시작한다.
 */
public class FileDataStore implements DataStore {
    static final String INVENTORY = "inventory.tsv";
    static final String MEMBERS = "members.tsv";
    static final String COUPONS = "coupons.tsv";
    static final String SALES = "sales.tsv";
    static final String STATE = "state.tsv";

    private final Path dir;

    public FileDataStore(Path dir) {
        this.dir = dir;
    }

    public Path getDirectory() { return dir; }

    @Override
    public void load(KioskService service) {
        try {
            loadInventory(service.getInventory());
            loadMembers(service.getMemberRepository());
            loadCoupons(service.getCouponRepository());
            loadSales(service);
            loadState(service);
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("저장된 데이터를 읽을 수 없습니다 (" + dir.toAbsolutePath() + "): " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized void save(KioskService service) {
        try {
            Files.createDirectories(dir);
            List<String> inventory = new ArrayList<>();
            service.getInventory().getAllStock().forEach((ing, qty) -> inventory.add(ing.name() + "\t" + qty));
            write(INVENTORY, inventory);

            List<String> members = new ArrayList<>();
            for (Member m : service.getMemberRepository().findAll()) {
                members.add(clean(m.getPhone()) + "\t" + clean(m.getName()) + "\t" + m.getPoints());
            }
            write(MEMBERS, members);

            List<String> coupons = new ArrayList<>();
            for (Coupon c : service.getCouponRepository().findAll()) {
                coupons.add(c.getCode() + "\t" + c.getType() + "\t" + c.getValue() + "\t"
                        + c.getMinOrderAmount() + "\t" + c.isUsed());
            }
            write(COUPONS, coupons);

            List<String> sales = new ArrayList<>();
            for (SalesRecord r : service.getSales().getAllRecords()) {
                sales.add(r.getOrderNumber() + "\t" + r.getAmount() + "\t" + r.getDiscount() + "\t"
                        + clean(r.getPaymentMethod()) + "\t" + r.getSoldAt() + "\t" + r.isRefunded() + "\t"
                        + String.join(";", r.getMenuNames()));
            }
            write(SALES, sales);

            write(STATE, List.of("date\t" + LocalDate.now(),
                    "lastOrderNumber\t" + service.getOrderQueue().getLastNumber()));
        } catch (IOException e) {
            throw new UncheckedIOException("데이터 저장 실패: " + dir.toAbsolutePath(), e);
        }
    }

    private void loadInventory(InventoryManager inventory) throws IOException {
        for (String[] row : read(INVENTORY)) {
            inventory.setStock(Ingredient.valueOf(row[0]), Integer.parseInt(row[1]));
        }
    }

    private void loadMembers(MemberRepository repo) throws IOException {
        List<String[]> rows = read(MEMBERS);
        if (!Files.exists(dir.resolve(MEMBERS))) return;
        repo.clear();
        for (String[] row : rows) {
            repo.register(new Member(row[0], row[1], Integer.parseInt(row[2])));
        }
    }

    private void loadCoupons(CouponRepository repo) throws IOException {
        List<String[]> rows = read(COUPONS);
        if (!Files.exists(dir.resolve(COUPONS))) return;
        repo.clear();
        for (String[] row : rows) {
            Coupon coupon = CouponRepository.create(row[1], row[0], Double.parseDouble(row[2]), Double.parseDouble(row[3]));
            coupon.setUsed(Boolean.parseBoolean(row[4]));
            repo.register(coupon);
        }
    }

    private void loadSales(KioskService service) throws IOException {
        List<SalesRecord> records = new ArrayList<>();
        for (String[] row : read(SALES)) {
            List<String> names = row.length > 6 && !row[6].isEmpty() ? Arrays.asList(row[6].split(";")) : List.of();
            records.add(new SalesRecord(Integer.parseInt(row[0]), Double.parseDouble(row[1]), Double.parseDouble(row[2]),
                    row[3], LocalDateTime.parse(row[4]), names, Boolean.parseBoolean(row[5])));
        }
        service.getSales().restore(records);
    }

    /** 같은 날 재시작하면 대기번호를 이어서 발급하고, 날짜가 바뀌면 1번부터 다시 시작한다. */
    private void loadState(KioskService service) throws IOException {
        String date = null;
        int lastNumber = 0;
        for (String[] row : read(STATE)) {
            if (row[0].equals("date")) date = row[1];
            if (row[0].equals("lastOrderNumber")) lastNumber = Integer.parseInt(row[1]);
        }
        if (LocalDate.now().toString().equals(date)) {
            service.getOrderQueue().setLastNumber(lastNumber);
        }
    }

    private List<String[]> read(String file) throws IOException {
        Path path = dir.resolve(file);
        List<String[]> rows = new ArrayList<>();
        if (!Files.exists(path)) return rows;
        for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
            if (!line.isBlank()) rows.add(line.split("\t", -1));
        }
        return rows;
    }

    /** 임시 파일에 쓴 뒤 교체하여, 저장 도중 종료되어도 기존 파일이 깨지지 않게 한다. */
    private void write(String file, List<String> lines) throws IOException {
        Path target = dir.resolve(file);
        Path tmp = dir.resolve(file + ".tmp");
        Files.write(tmp, lines, StandardCharsets.UTF_8);
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
    }

    private static String clean(String value) {
        return value.replaceAll("[\\t\\r\\n;]", " ");
    }
}
