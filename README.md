# ☕ SmartCafe Kiosk & Order Management System

고객의 맞춤형 음료 주문과 결제, 매장의 실시간 재고 차감, 주문 상태(대기→제조→픽업→완료) 관리, 매출 정산을 하나의 객체지향 아키텍처로 묶은 **콘솔 기반 무인 키오스크** 시스템입니다. (Java, 외부 라이브러리 없음)

---

## 1. 시스템 요구사항 / 컴파일 및 실행 방법

| 항목 | 요구사항 |
|---|---|
| JDK | **Java 17 이상** (`javac`, `jar`, `java` 명령 사용 가능해야 함) |
| OS | Windows / macOS / Linux |
| 터미널 | UTF-8 출력 지원 (Windows 스크립트는 `chcp 65001` 자동 설정) |

```bash
# macOS / Linux
./build.sh      # src 컴파일 → SmartCafeKiosk.jar 생성
./run.sh        # 실행 (jar 가 없으면 자동 빌드)
./test.sh       # 자동 테스트 실행

# Windows
build.bat
run.bat

# 직접 실행
java -jar SmartCafeKiosk.jar
```

* 관리자 비밀번호: **`1234`**
* 테스트용 회원 (포인트 결제): `010-1234-5678` (김민수, 20,000P), `010-9876-5432` (이지은, 3,000P)
* 카드 결제: 숫자 16자리(하이픈 허용). 5만원 이상만 할부(2~12개월) 가능

---

## 2. 기능 설명

### A. 고객 모드
1. **메뉴 조회**: `Coffee` / `NonCoffee` / `Dessert` 카테고리별 목록, 재고가 부족하면 `[품절]` 표시
2. **커스텀 옵션**: 음료는 온도(HOT/ICE), 사이즈(Regular / Large +500원)를 고른 뒤 추가 옵션을 여러 개 선택
   * 샷 추가 +500원 (커피만, 중복 가능) · 바닐라 시럽 +500원 (중복 가능) · 휘핑크림 +700원 · 두유 변경 +500원 (우유가 들어간 음료만)
3. **장바구니**: 동일 구성은 묶어서 표시하고 항목 삭제 가능. 담을 때 **장바구니에 이미 담긴 수량까지 합산해 재고를 확인**
4. **결제**
   * 신용카드: 카드번호 검증, 일시불/할부, 승인번호 발급
   * 현금: 투입 금액 입력, 거스름돈 자동 계산 (부족하면 실패)
   * 포인트: 전화번호로 회원 조회, 포인트 차감 후 결제 금액의 5% 적립
5. **영수증 및 대기번호**: 기본 가격, 옵션별 가격, 소계, 결제 상세(승인번호/거스름돈/잔여 포인트) 출력

### B. 관리자 모드 (비밀번호 인증, 3회 실패 시 차단)
1. **재고 관리**: 재료별 수량과 `[부족]`/`[소진]` 경고, 현재 품절 메뉴 표시, 입고(충전) 처리
2. **주문 상태 제어**: 진행 중인 주문을 `WAITING → PREPARING → READY_FOR_PICKUP → COMPLETED` 순으로 변경 (픽업 준비 시 고객 호출 메시지)
3. **매출 정산**: 금일 총 주문 건수·매출액, 결제 수단별 매출과 비율(막대그래프), 인기 메뉴 Best 3

---

## 3. 프로젝트 구조

```
src/com/smartcafe/
├── Main.java                 # 진입점
├── KioskService.java         # Facade: 주문 생성(옵저버 등록), 재고 확인, 결제, 관리자 인증
├── menu/                     # MenuItem(추상), Beverage(추상), Coffee, NonCoffee, Dessert, MenuBoard, enum
├── decorator/                # OptionDecorator(추상), Shot/Syrup/WhipCream/SoyMilk Decorator, OptionType
├── payment/                  # PaymentStrategy, Card/Cash/PointPayment, PaymentResult, Member(Repository)
├── order/                    # Order(Subject), OrderObserver, OrderQueue, OrderStatus, OrderLine
├── manager/                  # InventoryManager, SalesManager (Singleton + Observer), SalesRecord
└── ui/                       # ConsoleKiosk(고객/관리자 화면), ConsoleInput(입력 검증)
test/com/smartcafe/SmartCafeTests.java   # 의존성 없는 자동 테스트 (12개)
docs/uml/                                # PlantUML 원본(.puml) + 렌더링 이미지(.png)
```

---

## 4. 객체지향 개념 및 디자인 패턴 적용

| 개념 / 패턴 | 적용 위치 | 효과 |
|---|---|---|
| **상속 & 다형성** | `MenuItem` ← `Beverage` ← `Coffee`/`NonCoffee`, `MenuItem` ← `Dessert` | `Order`는 `List<MenuItem>`만 다루고 `getCost()`/`getDescription()`/`getIngredients()`를 다형적으로 호출 |
| **캡슐화** | `InventoryManager`의 재고 Map, `Member.points` (package-private 변경 메서드) | 재고와 포인트는 정해진 메서드로만 변경되고 검증을 거침 |
| **Decorator** | `OptionDecorator extends MenuItem` + `MenuItem wrapped` | 런타임에 옵션을 겹겹이 감싸 가격, 설명, **필요 재료**까지 확장 (예: `아메리카노(ICE/Large) + 샷 추가 + 바닐라 시럽 추가`) |
| **Strategy** | `PaymentStrategy` ← `CardPayment`/`CashPayment`/`PointPayment` | `Order.checkout(PaymentStrategy)`는 구현을 모름. 카카오페이 등 신규 수단은 클래스 하나만 추가 (OCP) |
| **Singleton** | `InventoryManager.getInstance()`, `SalesManager.getInstance()` | private 생성자 + 정적 인스턴스로 시스템 전체에서 재고/매출 데이터를 하나로 유지 |
| **Observer** | `Order`(Subject) → `OrderObserver` ← `InventoryManager`, `SalesManager`, `OrderQueue` | 결제가 성공하면 `Order`가 옵저버에 알리고 재고 차감, 매출 기록, 대기열 등록이 자동 실행됨. `Order`는 이들의 구체 타입을 모름 |
| **Facade** | `KioskService` | UI는 서비스 하나만 사용. 주문 생성 시 옵저버 등록을 한 곳에서 처리 |

### 주요 구현 이슈
* **데코레이터와 재고 연동**: 각 데코레이터가 `adjustIngredients()`로 재료를 추가하거나 대체(두유 변경은 우유를 두유로 대체)하므로, 옵션까지 반영한 정확한 재고 차감이 가능합니다.
* **품절 판단**: 기본 레시피를 1개도 만들 수 없으면 품절로 표시합니다. 장바구니에 담을 때와 결제 직전에 한 번 더 확인해서 재고가 음수가 되지 않게 했습니다.
* **결제 실패 시 부작용 없음**: 결제가 성공한 경우에만 대기번호를 발급하고 옵저버에 알립니다. 실패하면 재고, 매출, 대기열 모두 바뀌지 않습니다.
* **원본 카탈로그 보호**: `Beverage.withOptions()`가 새 인스턴스를 만들기 때문에 메뉴판 객체는 바뀌지 않습니다.
* **인기 메뉴 집계**: `getBaseItem()`으로 데코레이터 체인의 원본 메뉴를 찾아, 옵션이 달라도 같은 메뉴로 집계합니다.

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
3. 포인트 결제: `010-9876-5432`(3,000P)로 시도해서 실패 → `010-1234-5678`로 결제, 5% 적립 확인
4. 관리자 모드(1234) → 재고 현황(차감 확인) → 치즈케이크 입고 → 주문 상태 WAITING→PREPARING→READY(호출)→COMPLETED → 매출 정산
