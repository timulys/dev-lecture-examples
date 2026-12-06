# BFF 패턴으로 모바일과 웹 API 응답 나누기

같은 주문과 배송 데이터를 공용 API, 모바일 주문 카드, 웹 주문 상세에서 각각 조회합니다. 모바일 주문 카드에 배송 요약을 추가하고 두 화면의 응답을 다시 비교합니다.

## 준비

- Java 17, Maven 3.6.3 이상, `curl`
- Spring Boot 3.5.9는 Maven이 가져옵니다.
- 예제 서버는 기본적으로 이 컴퓨터의 `127.0.0.1:8080`에서만 접속을 받습니다. 포트를 바꾸려면 실행 전에 `SERVER_PORT`를 지정하고 조회 주소에도 같은 포트를 쓰세요.

## 비교 전 응답

```sh
./run.sh test
./run.sh build
./run.sh serve
```

서버를 띄운 채 다른 터미널에서 각 주소를 호출합니다. 결과를 여러 줄로 보고 싶다면 명령 끝에 `| jq .`를 붙이세요.

```sh
curl -fsS http://127.0.0.1:8080/shared/orders/A-104
curl -fsS http://127.0.0.1:8080/mobile/orders/A-104
curl -fsS http://127.0.0.1:8080/web/orders/A-104
```

공용 API와 웹 API에서는 상품 `텀블러`, `필터`와 배송 이력 `물류센터 접수`, `배송 출발`까지 읽을 수 있습니다. 모바일 API에서는 주문 번호, 배송 상태 `IN_TRANSIT`, 도착 예정일 `2026-12-08`을 받습니다.

## 모바일 요약 추가

서버를 실행한 터미널에서 Ctrl+C를 누른 뒤 아래 명령으로 다시 실행합니다. 같은 코드에서 모바일 요약을 켜는 설정입니다.

```sh
./run.sh serve-with-summary
```

```sh
curl -fsS http://127.0.0.1:8080/mobile/orders/A-104
curl -fsS http://127.0.0.1:8080/web/orders/A-104
curl -fsS http://127.0.0.1:8080/mobile/orders/B-205
curl -fsS http://127.0.0.1:8080/mobile/orders/C-306
curl -s -o /dev/null -w '%{http_code}\n' http://127.0.0.1:8080/mobile/orders/X-999
```

- 모바일 주문 `A-104`에는 `deliverySummary`가 추가됩니다. 값은 `배송 중 · 12월 8일 도착 예정`입니다.
- 웹 주문 `A-104`는 처음과 같은 필드와 값을 반환합니다.
- 주문 `B-205`의 도착 예정일은 `null`이고 모바일 요약은 `배송 준비 중`입니다.
- 배송은 시작했지만 도착 예정일이 없는 주문 `C-306`의 요약은 `도착 예정일 미정`입니다.
- 없는 주문 `X-999`를 조회하면 HTTP `404`가 반환됩니다.

## 코드 위치

| 파일 | 담당하는 동작 |
|---|---|
| [OrderService.java](src/main/java/lecture/bff/OrderService.java) | 주문 번호와 상품을 찾고 없는 주문에 404를 반환하도록 처리합니다. |
| [ShippingService.java](src/main/java/lecture/bff/ShippingService.java) | 배송 상태와 도착 예정일, 배송 이력을 읽습니다. |
| [SharedOrderApi.java](src/main/java/lecture/bff/SharedOrderApi.java) | 비교에 사용할 공용 응답을 만듭니다. |
| [MobileOrderApi.java](src/main/java/lecture/bff/MobileOrderApi.java) | 앱에 보낼 주문 카드와 배송 안내 문구를 만듭니다. |
| [WebOrderApi.java](src/main/java/lecture/bff/WebOrderApi.java) | 웹 상세 화면에 필요한 상품과 배송 정보를 전달합니다. |
| [OrderRoutesTest.java](src/test/java/lecture/bff/OrderRoutesTest.java) | 실제 HTTP 요청으로 변경 전후의 필드와 값, 404를 비교합니다. |

예제는 주문·배송 데이터와 화면별 API를 하나의 Spring Boot 프로세스에 올립니다. 화면별 응답을 만드는 책임과 변경 범위를 확인할 수 있습니다. 화면마다 따로 배포할 경우 각 서비스의 주소, 배포, 장애 대응도 관리해야 합니다.
