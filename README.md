# ☕ SmartCafe Kiosk & Order Management System

고객의 맞춤형 음료 주문과 결제, 매장의 실시간 재고 차감, 주문 상태(대기→제조→픽업→완료) 관리, 매출 정산을 하나의 객체지향 아키텍처로 묶은 **콘솔 기반 무인 키오스크** 시스템입니다. (Java, 외부 라이브러리 없음)

---

## 1. 시스템 요구사항 / 컴파일 및 실행 방법

| 항목 | 요구사항 |
|---|---|
| Java | **실행만: Java 11 이상(JRE)**. 빌드까지 하려면 JDK 11 이상 (`javac`, `jar`) |
| OS | Windows / macOS / Linux |
| 터미널 | UTF-8 출력 지원 (Windows 스크립트는 `chcp 65001` 자동 설정) |

```bash
# macOS / Linux
./build.sh      # src 컴파일 → SmartCafeKiosk.jar 생성
./run.sh        # 실행 (jar 가 없으면 자동 빌드)
./test.sh       # 자동 테스트 실행

# Windows (더블클릭 가능, 빌드된 SmartCafeKiosk.jar 포함)
run.bat         # 바로 실행
build.bat       # 소스를 수정한 뒤 jar 다시 빌드 (JDK 필요)

# 직접 실행 (인자: 데이터 저장 폴더, 기본값 ./data)
java -jar SmartCafeKiosk.jar [dataDir]
```

* 관리자 비밀번호: **`1234`**
* 기본 회원: `010-1234-5678` (김민수, 20,000P), `010-9876-5432` (이지은, 3,000P)
* 기본 쿠폰 (각 1회용): `WELCOME1000` (1,000원 할인, 5,000원 이상), `SALE10` (10% 할인), `VIP3000` (3,000원 할인, 10,000원 이상)
* 재고, 회원 포인트, 쿠폰 사용 여부, 매출, 마지막 대기번호는 `data/` 폴더에 저장되어 재시작 후에도 유지됩니다. `data/` 폴더를 지우면 기본값으로 다시 시작합니다.
* 카드 결제: 숫자 16자리(하이픈 허용). 5만원 이상만 할부(2~12개월) 가능

---

## 2. 기능 설명

### A. 고객 모드
1. **메뉴 조회**: `Coffee` / `NonCoffee` / `Dessert` 카테고리별 목록, 재고가 부족하면 `[품절]` 표시
2. **커스텀 옵션**: 음료는 온도(HOT/ICE), 사이즈(Regular / Large +500원)를 고른 뒤 추가 옵션을 여러 개 선택
   * 샷 추가 +500원 (커피만, 중복 가능) · 바닐라 시럽 +500원 (중복 가능) · 휘핑크림 +700원 · 두유 변경 +500원 (우유가 들어간 음료만)
3. **장바구니**: 동일 구성은 묶어서 표시하고 항목 삭제 가능. 담을 때 **장바구니에 이미 담긴 수량까지 합산해 재고를 확인**
4. **쿠폰 할인**: 정액 또는 정률 쿠폰 코드 입력. 최소 주문 금액과 1회 사용 제한을 검증하며, 쿠폰은 결제에 성공해야만 사용 처리됩니다.
5. **결제**
   * 신용카드: 카드번호 검증, 일시불/할부, 승인번호 발급
   * 현금: 투입 금액 입력, 거스름돈 자동 계산 (부족하면 실패)
   * 포인트: 전화번호로 회원 조회 후 보유 포인트 차감
6. **포인트 적립 (모든 결제 수단)**: 카드나 현금 결제 시 전화번호를 입력하면 결제 금액의 5%를 적립하고, 미등록 번호면 즉석 회원 가입을 안내합니다. 포인트 결제도 5% 적립됩니다.
7. **영수증 및 대기번호**: 기본 가격, 옵션별 가격, 소계, 쿠폰 할인, 결제 상세(승인번호/거스름돈), 적립 포인트 출력

### B. 관리자 모드 (비밀번호 인증, 3회 실패 시 차단)
1. **재고 관리**: 재료별 수량과 `[부족]`/`[소진]` 경고, 현재 품절 메뉴 표시, 입고(충전) 처리
2. **주문 상태 제어**: 진행 중인 주문을 `WAITING → PREPARING → READY_FOR_PICKUP → COMPLETED` 순으로 변경 (픽업 준비 시 고객 호출 메시지)
3. **주문 취소/환불**: `WAITING`·`PREPARING` 상태의 주문은 결제한 수단으로 환불됩니다(카드 승인 취소, 현금 반환, 포인트 복원). 이때 매출은 환불 처리되고, 적립 포인트는 회수되고, 쿠폰은 복원됩니다. 재고는 제조 전(`WAITING`)에 취소한 경우에만 되돌립니다.
4. **매출 정산**: 금일 총 주문 건수·매출액, 쿠폰 할인액, 취소/환불 건수·금액(매출에서 제외), 결제 수단별 매출과 비율(막대그래프), 인기 메뉴 Best 3
5. **회원/쿠폰 현황**: 회원별 보유 포인트, 쿠폰별 사용 여부

---

## 3. 프로젝트 구조

```
src/com/smartcafe/
├── Main.java                 # 진입점
├── KioskService.java         # Facade: 주문 생성(옵저버 등록), 재고 확인, 결제, 관리자 인증
├── menu/                     # MenuItem(추상), Beverage(추상), Coffee, NonCoffee, Dessert, MenuBoard, enum
├── decorator/                # OptionDecorator(추상), Shot/Syrup/WhipCream/SoyMilk Decorator, OptionType
├── payment/                  # PaymentStrategy(pay/refund), Card/Cash/PointPayment, PaymentResult, Member(Repository)
├── coupon/                   # Coupon(추상), FixedAmountCoupon, PercentCoupon, CouponRepository
├── order/                    # Order(Subject), OrderObserver, OrderQueue, OrderStatus, OrderLine
├── manager/                  # InventoryManager, SalesManager (Singleton + Observer), RewardManager (Observer), SalesRecord
├── persistence/              # DataStore, FileDataStore (data/*.tsv 저장/복원)
└── ui/                       # ConsoleKiosk(고객/관리자 화면), ConsoleInput(입력 검증)
test/com/smartcafe/SmartCafeTests.java   # 의존성 없는 자동 테스트 (17개)
docs/uml/                                # PlantUML 원본(.puml) + 렌더링 이미지(.png)
```

---

## 4. 객체지향 개념 및 디자인 패턴 적용

| 개념 / 패턴 | 적용 위치 | 효과 |
|---|---|---|
| **상속 & 다형성** | `MenuItem` ← `Beverage` ← `Coffee`/`NonCoffee`, `MenuItem` ← `Dessert` | `Order`는 `List<MenuItem>`만 다루고 `getCost()`/`getDescription()`/`getIngredients()`를 다형적으로 호출 |
| **캡슐화** | `InventoryManager`의 재고 Map, `Member.points` (package-private 변경 메서드) | 재고와 포인트는 정해진 메서드로만 변경되고 검증을 거침 |
| **Decorator** | `OptionDecorator extends MenuItem` + `MenuItem wrapped` | 런타임에 옵션을 겹겹이 감싸 가격, 설명, **필요 재료**까지 확장 (예: `아메리카노(ICE/Large) + 샷 추가 + 바닐라 시럽 추가`) |
| **Strategy** | `PaymentStrategy` ← `CardPayment`/`CashPayment`/`PointPayment` | `Order.checkout()`/`cancel()`은 구현을 모른 채 `pay()`/`refund()`를 호출. 카카오페이 등 신규 수단은 클래스 하나만 추가 (OCP) |
| **추상 클래스 + 다형성 (쿠폰)** | `Coupon` ← `FixedAmountCoupon`/`PercentCoupon` | 할인 계산(`rawDiscount`)만 하위 클래스가 정의. 최소 금액 검증과 1회 사용 처리는 공통 |
| **Singleton** | `InventoryManager.getInstance()`, `SalesManager.getInstance()` | private 생성자 + 정적 인스턴스로 시스템 전체에서 재고/매출 데이터를 하나로 유지 |
| **Observer** | `Order`(Subject) → `OrderObserver` ← `InventoryManager`, `SalesManager`, `RewardManager`, `OrderQueue` | 결제 확정 시 재고 차감, 매출 기록, 포인트 적립, 대기열 등록이 자동 실행되고, 취소 시에는 재고 복원, 매출 환불, 적립 회수가 실행됨. 포인트 적립 기능은 `Order`나 결제 코드를 고치지 않고 옵저버 하나만 추가해 구현 |
| **Facade** | `KioskService` | UI는 서비스 하나만 사용. 주문 생성 시 옵저버 등록과 변경 후 저장을 한 곳에서 처리 |
| **인터페이스 분리 (저장소)** | `DataStore` ← `FileDataStore` | 테스트에서는 저장소 없이 메모리만 쓰고, 실행 시에만 파일 저장. DB로 바꿀 때도 서비스 코드는 그대로 |

### 주요 구현 이슈
* **데코레이터와 재고 연동**: 각 데코레이터가 `adjustIngredients()`로 재료를 추가하거나 대체(두유 변경은 우유를 두유로 대체)하므로, 옵션까지 반영한 정확한 재고 차감이 가능합니다.
* **품절 판단**: 기본 레시피를 1개도 만들 수 없으면 품절로 표시합니다. 장바구니에 담을 때와 결제 직전에 한 번 더 확인해서 재고가 음수가 되지 않게 했습니다.
* **결제 실패 시 부작용 없음**: 결제가 성공한 경우에만 대기번호를 발급하고 옵저버에 알립니다. 실패하면 재고, 매출, 대기열 모두 바뀌지 않습니다.
* **원본 카탈로그 보호**: `Beverage.withOptions()`가 새 인스턴스를 만들기 때문에 메뉴판 객체는 바뀌지 않습니다.
* **인기 메뉴 집계**: `getBaseItem()`으로 데코레이터 체인의 원본 메뉴를 찾아, 옵션이 달라도 같은 메뉴로 집계합니다.
* **취소 시 일관성**: 환불(`refund()`)에 성공해야만 `CANCELLED`로 바뀌고 옵저버에 알립니다. 이미 사용한 적립 포인트는 남은 잔액까지만 회수합니다.
* **안전한 저장**: 임시 파일에 먼저 쓴 뒤 교체하므로 저장 도중 종료되어도 기존 데이터가 깨지지 않습니다. 같은 날 재시작하면 대기번호가 이어지고, 날짜가 바뀌면 1번부터 다시 시작합니다.
* **알려진 제한**: 처리 중인 주문 대기열은 메모리에만 있어, 재시작하면 진행 중이던 주문을 다시 불러오지 못합니다. (매출과 재고에는 이미 반영되어 있습니다.)

---

## 5. UML 다이어그램

`docs/uml/*.puml`을 수정한 뒤 `java -jar plantuml.jar -charset UTF-8 -tpng docs/uml/*.puml`로 다시 렌더링합니다. (use case 다이어그램은 Graphviz가 필요합니다.)

### 유스케이스 다이어그램
![Use Case](docs/uml/usecase.png)

### 클래스 다이어그램
![Class](docs/uml/class.png)

### 액티비티 다이어그램
![Activity](docs/uml/activity.png)

---

## 6. 시연 시나리오 (발표용)
1. 고객 모드 → Coffee → 아메리카노 → ICE / Large → 샷 추가 + 바닐라 시럽 → 2잔 → 현금 20,000원 결제 → 영수증/거스름돈 확인
2. 디저트 → 뉴욕 치즈케이크(재고 5) 6개 담기 시도 → 재고 부족 안내
3. 쿠폰 `SALE10` 적용 → 카드 결제 시 새 전화번호 입력 → 즉석 회원 가입 → 5% 적립 확인
4. 포인트 결제: `010-9876-5432`(3,000P)로 시도해서 실패 → `010-1234-5678`로 결제, 차감과 적립 확인
5. 관리자 모드(1234) → 재고 현황(차감 확인) → 치즈케이크 입고 → 주문 상태 WAITING→PREPARING→READY(호출)→COMPLETED
6. 다른 주문을 WAITING 상태에서 취소/환불 → 재고 복원, 쿠폰 복원, 적립 회수 확인 → 매출 정산에서 환불 건 확인
7. 프로그램 종료 후 재실행 → 재고, 포인트, 매출이 유지되는지 확인
