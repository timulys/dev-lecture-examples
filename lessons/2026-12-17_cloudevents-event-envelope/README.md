# CloudEvents로 여러 서비스의 이벤트 형식 맞추기

주문 생성과 결제 완료 이벤트를 같은 Spring 수신 주소에 보냅니다. 수신기는 `type`으로 처리기를 고르고, `source`와 `id`가 모두 같은 이벤트는 처리 횟수에 다시 넣지 않습니다.

## 실행 환경

- Java 17 이상을 사용합니다. 예제는 Java 17과 Spring Boot 3.5.16에서 실행했습니다.
- Maven Wrapper가 필요할 때 Maven과 라이브러리를 내려받습니다. 첫 실행에는 인터넷 연결이 필요합니다.
- 예제는 루프백 주소에서 실제 HTTP 서버를 엽니다. 결제 처리기는 검증 결과와 처리기 이름만 돌려줍니다. 처리 이력은 실행 중인 서버의 메모리에 둡니다.

## 빌드와 실행

프로젝트 루트에서 다음 명령을 실행합니다.

```sh
./mvnw -B -ntp clean package
java -jar target/cloud-events-1.0.0.jar demo
```

첫 명령은 실제 HTTP 요청으로 테스트를 실행하고 JAR를 만듭니다. 두 번째 명령은 빈 포트를 골라 서버를 띄운 뒤, Java HTTP 클라이언트로 다섯 요청을 보냅니다. 실습이 끝나면 서버도 종료됩니다. 명령을 다시 실행하면 비어 있는 처리 이력에서 시작합니다.

```text
order | 200 | processed | order-notice | 1
payment | 200 | processed | payment-notice | 2
order-replay | 200 | duplicate | none | 2
payment-invalid | 400 | Expected a positive integer amount
payment-repaired | 200 | processed | payment-notice | 3
```

- 첫 두 요청의 `id`는 `evt-1`로 같습니다. 출처가 `/orders`와 `/payments`로 달라 각각 처리됩니다.
- 세 번째 요청은 처음과 같은 주문 이벤트입니다. 수신기가 메모리에 기록한 출처와 식별자가 모두 일치하며, 응답의 처리 횟수는 2로 유지됩니다.
- 네 번째 요청은 금액이 0이어서 예제의 결제 규칙을 통과하지 못합니다. 금액을 8000으로 고친 다섯 번째 요청은 같은 `/payments`와 `evt-2` 조합으로 들어와 처리됩니다. 실패한 요청의 조합은 처리 목록에 남지 않았습니다.

## 코드 위치

| 파일 | 역할 |
| --- | --- |
| `src/main/resources/events/order.json`, `payment.json` | 업무 데이터가 서로 다른 두 이벤트 |
| `src/main/resources/events/payment-invalid.json`, `payment-repaired.json` | 금액 검증 실패와 정정 요청 |
| `src/main/java/lesson/events/EventDemo.java` | 예제 파일을 실제 HTTP 요청으로 전송 |
| `src/main/java/lesson/events/EventController.java` | `POST /events`에서 구조화 JSON 수신 |
| `src/main/java/lesson/events/Message.java` | 공통 항목의 값과 예제 본문 형식 확인 |
| `src/main/java/lesson/events/EventReceiver.java` | 종류별 처리기 선택과 처리 이력 기록 |
| `src/test/java/lesson/events/EventHttpTest.java` | 정상·중복·잘못된 입력과 실패 후 상태 확인 |
