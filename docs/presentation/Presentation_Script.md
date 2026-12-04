# SmartCafe Kiosk: Presentation Script (about 8 minutes)

Slides: `SmartCafe_Presentation.pptx` (the English script is also in each slide's speaker notes).  
Timing: **What** about 2 min (slides 1–5), **How** about 1 min (slides 6–8), **Demo** about 5 min (slide 9), conclusion about 20 s.

> Replace `[Name]` with your name. Below each English line is a Korean translation for reference.

## Slide 1. Title (0:00–0:15)

Hello everyone. I'm [Name] from the School of Software. Today I'm going to present my project, the SmartCafe Kiosk and Order Management System. It is a self-service café kiosk that I designed and built with object-oriented programming in Java.

> 안녕하세요, 소프트웨어학부 [이름]입니다. 오늘 발표할 프로젝트는 SmartCafe 키오스크 및 주문 관리 시스템입니다. 자바 객체지향 프로그래밍으로 설계하고 구현한 카페 무인 키오스크입니다.

## Slide 2. Why a Café Kiosk? (0:15–0:40)

Why a café kiosk? Café orders look simple, but they are a good object-oriented problem. Every drink can be customized in many ways, customers pay in different ways, and every order has to update the stock, the sales and the order queue. Also, cafés keep adding new options and payment methods. So my goal was to build one system that covers everything from ordering to settlement, with a design that can be extended without changing existing code.

> 왜 카페 키오스크일까요? 카페 주문은 단순해 보이지만 객체지향 설계에 좋은 문제입니다. 음료마다 옵션이 다양하고, 결제 수단도 여러 가지이며, 주문 하나가 재고, 매출, 주문 대기열을 모두 바꿔야 합니다. 또 카페는 새 옵션과 결제 수단을 계속 추가합니다. 그래서 주문부터 정산까지 하나로 다루면서, 기존 코드를 고치지 않고 확장할 수 있는 시스템을 목표로 했습니다.

## Slide 3. What It Does (0:40–1:15)

The system has two modes. In customer mode, the customer browses the menu by category, chooses hot or iced, regular or large, and adds any number of options like an extra shot or vanilla syrup. They can use a coupon and pay by card, cash or points, and members get five percent back. After payment they get a waiting number and a receipt. In admin mode, protected by a password, the manager can check and restock ingredients, move orders through the preparation states, cancel and refund orders, and see the daily sales report. All data is saved to files, so nothing is lost when the program restarts.

> 시스템은 두 가지 모드로 되어 있습니다. 고객 모드에서는 카테고리별로 메뉴를 보고, 온도와 사이즈를 고르고, 샷 추가나 바닐라 시럽 같은 옵션을 원하는 만큼 추가합니다. 쿠폰을 쓰고 카드, 현금, 포인트로 결제하며 회원은 5%를 적립받습니다. 결제가 끝나면 대기번호와 영수증이 나옵니다. 비밀번호로 보호되는 관리자 모드에서는 재고 확인과 입고, 주문 상태 변경, 주문 취소와 환불, 매출 정산을 할 수 있습니다. 모든 데이터는 파일에 저장되어 재시작해도 유지됩니다.

## Slide 4. Use-Case Diagram (1:15–1:40)

Here is the use-case diagram. There are three actors: the customer, the admin and an external payment system for card approval. For the customer, 'Pay' is extended by the three payment methods and by applying a coupon or earning points, and it always includes getting the receipt and waiting number. For the admin, every use case includes the admin login.

> 유스케이스 다이어그램입니다. 액터는 고객, 관리자, 그리고 카드 승인을 위한 외부 결제 시스템 세 개입니다. 고객의 '결제하기'는 세 가지 결제 수단과 쿠폰 적용, 포인트 적립으로 확장(extend)되고, 영수증과 대기번호 발급을 항상 포함(include)합니다. 관리자의 모든 유스케이스는 관리자 로그인을 포함합니다.

## Slide 5. Activity Diagram (1:40–2:00)

The activity diagram shows the order flow. The customer selects a menu item, and if it is out of stock, they are sent back to choose again. Then they choose options, review the cart and pay. If the payment fails, they can try again. If it succeeds, four tasks run in parallel, shown with the fork and join bars: deducting stock, recording the sale, rewarding points and adding the order to the queue. Finally, the receipt is printed.

> 액티비티 다이어그램은 주문 흐름을 보여 줍니다. 메뉴를 고르고, 재고가 없으면 다시 고르게 됩니다. 옵션을 고르고 장바구니를 확인한 뒤 결제합니다. 결제에 실패하면 다시 시도할 수 있습니다. 성공하면 Fork/Join 바로 표시한 네 가지 작업, 즉 재고 차감, 매출 기록, 포인트 적립, 대기열 등록이 병렬로 실행되고 마지막에 영수증이 출력됩니다.

## Slide 6. Architecture & Class Diagram (2:00–2:20)

Now, how did I build it? It is written in pure Java with no external libraries: 43 classes in 9 packages, and about 2,300 lines. The console UI only talks to one facade class, KioskService, and the core is built from four design patterns, which I will explain now.

> 이제 어떻게 구현했는지 설명하겠습니다. 외부 라이브러리 없이 순수 자바로 작성했고, 9개 패키지에 43개 클래스, 약 2,300줄로 구성됩니다. 콘솔 UI는 KioskService라는 퍼사드 클래스 하나만 사용하고, 핵심은 네 가지 디자인 패턴입니다.

## Slide 7. Decorator & Strategy (2:20–2:40)

For drink options I used the Decorator pattern. An option decorator is a menu item and also wraps a menu item, so options can be stacked at run time. Each layer adds its price, its description and even its ingredients, so stock is always correct. For payments I used the Strategy pattern. Card, cash and point payment implement the same interface, so the order just calls pay or refund. Adding a new method like KakaoPay only needs one new class.

> 음료 옵션에는 데코레이터 패턴을 사용했습니다. 옵션 데코레이터는 메뉴 아이템이면서 다른 메뉴 아이템을 감싸기 때문에 실행 중에 옵션을 겹겹이 쌓을 수 있습니다. 각 층이 가격, 설명, 재료까지 더하므로 재고도 정확합니다. 결제에는 전략 패턴을 사용했습니다. 카드, 현금, 포인트 결제가 같은 인터페이스를 구현하므로 주문은 pay나 refund만 호출하면 됩니다. 카카오페이 같은 새 결제 수단은 클래스 하나만 추가하면 됩니다.

## Slide 8. Singleton & Observer (2:40–3:00)

Finally, Singleton and Observer work together. The inventory manager and the sales manager are singletons, so the whole store shares exactly one stock and one sales ledger. The order is the subject of the Observer pattern. When a payment succeeds, it notifies its observers, and stock, sales, points and the queue are all updated automatically. When I added the reward feature late in the project, I only wrote one new observer. I did not change the order class at all. Now let me show you the demo.

> 마지막으로 싱글톤과 옵저버 패턴이 함께 동작합니다. 재고 관리자와 매출 관리자는 싱글톤이라 매장 전체에서 재고와 매출 장부가 하나뿐입니다. 주문은 옵저버 패턴의 주체(Subject)입니다. 결제가 성공하면 옵저버들에게 알리고, 재고, 매출, 포인트, 대기열이 자동으로 갱신됩니다. 프로젝트 후반에 포인트 적립 기능을 추가할 때도 옵저버 하나만 새로 만들었고 Order 클래스는 전혀 고치지 않았습니다. 이제 시연을 보여 드리겠습니다.

## Slide 9. Live Demo (3:00–8:00)

Before you start: delete the `data` folder so the demo begins from the default data, then run `run.bat` and keep the console window large.

| # | Time | Input | What to say |
|---|---|---|---|
| 1 | 3:00 | `1` customer → `1` menu → `1` Coffee → `1` Americano → `2` ICE → `2` Large → option `1` shot → `2` syrup → `0` → quantity `1` | "Let me order an iced large Americano. I add an extra shot and vanilla syrup. You can see that the description and the price grow with every option. This is the Decorator pattern at work." |
| 2 | 3:35 | `1` → `1` → `2` Café Latte → `1` HOT → `1` Regular → `4` soy milk → `0` → `1`, then `2` to show the cart → `0` | "The soy-milk option is offered only for drinks with milk, and it replaces the milk in the inventory." |
| 3 | 4:00 | `3` pay → coupon `SALE10` → `1` card → phone `010-1234-5678` → card `1234-5678-9012-3456` → Enter | "I apply a ten percent coupon and pay by card. The member earns five percent. Here is the receipt with every option, the masked card number and waiting number one." |
| 4 | 4:40 | `1` → `1` → `2` NonCoffee → `1` Chocolate Latte → `2` → `1` → `0` → quantity `2` → `3` → Enter → `2` cash → Enter → `5000` | "Now I pay nine thousand won with only five thousand in cash. The payment is rejected and nothing changes." |
| 5 | 5:00 | `3` → Enter → `2` → Enter → `10000` → Enter | "With ten thousand won it succeeds, and the change is calculated automatically." |
| 6 | 5:15 | `1` → `1` → `3` Dessert → `3` Macaron → `2` → `3` → Enter → `3` points → `010-1234-5678` → Enter | "This time I pay with membership points. The points are deducted and five percent is rewarded again." |
| 7 | 5:40 | `1` → `1` → `3` → `1` Cheesecake → `5` → `3` → Enter → `2` → Enter → `30000` → Enter, then `1` → `1` → `3` → `1` → `0` → `0` | "There were only five cheesecakes left. After this order, the cheesecake is automatically marked as sold out and cannot be selected." |
| 8 | 6:15 | `2` admin → `0000` (wrong) → `1234` → `1` inventory → `2` restock → `11` cheesecake → `10` | "In admin mode, the inventory already shows every deduction, including the extra shot. I restock ten cheesecakes, and the item is available again." |
| 9 | 6:50 | `3` queue → `1` → `1` → `1` → `1` → `1` → `1` | "Order one moves from waiting to preparing to ready. The customer is called, and then the order is completed." |
| 10 | 7:20 | `2` → `2` → `y` → `0` | "Now I cancel order two. The cash is refunded and the ingredients go back into stock." |
| 11 | 7:40 | `4` sales report → `5` members/coupons → `0` → `0` exit | "The sales report shows the total revenue without the refunded order, the share of each payment method and the best sellers. All of this is saved to files, so it is still there after a restart." |

If the live demo fails, use slides 10 and 11 (backup screenshots).

## Slide 12. Conclusion (after demo (~20 s))

To conclude, SmartCafe covers the full flow from ordering to settlement, keeps stock accurate for every option combination, and rolls back everything when an order is cancelled. The biggest lesson for me was that design patterns really make a program open for extension: adding the reward feature took just one new class. In the future I would like to add a graphical interface, a real payment gateway and a database.

> 정리하겠습니다. SmartCafe는 주문부터 정산까지 전체 흐름을 다루고, 어떤 옵션 조합이든 재고를 정확하게 계산하며, 주문을 취소하면 모든 변경을 되돌립니다. 가장 크게 배운 점은 디자인 패턴이 프로그램을 확장하기 쉽게 만든다는 것입니다. 포인트 적립 기능도 클래스 하나로 추가할 수 있었습니다. 앞으로는 GUI, 실제 결제 연동, 데이터베이스를 추가하고 싶습니다.

## Slide 13. Thank you (—)

Thank you for listening. I'm happy to answer any questions.

> 들어 주셔서 감사합니다. 질문 있으시면 답변드리겠습니다.
