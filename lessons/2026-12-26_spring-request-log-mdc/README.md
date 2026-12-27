# 스프링 로그에 요청 ID를 붙여 오류가 난 요청 찾기

주문 서버에서 응답 헤더의 요청 ID로 관련 로그를 찾습니다. 주문 서버가 재고 서버를 호출할 때는 두 서버의 로그와 Zipkin에서 같은 추적 ID를 확인합니다.

## 실행 환경

JDK 17 이상과 Docker가 필요합니다. Maven Wrapper는 Maven 3.9.9를 사용합니다. 예제 버전은 Spring Boot 3.5.16과 Zipkin 3.5.1입니다. 자동 확인에는 Python 3도 필요합니다.

프로젝트 폴더에서 빌드합니다.

```sh
./mvnw clean package
```

같은 폴더를 열어 둔 터미널에서 Zipkin을 시작합니다.

```sh
docker run --rm -d --name request-tracing-zipkin \
  -p 127.0.0.1:29411:9411 openzipkin/zipkin:3.5.1
```

주문 서버와 재고 서버는 각각 별도 터미널에서 실행합니다. 영상의 명령으로 출력을 보려면 아래처럼 로그를 파일에도 남깁니다.

```sh
mkdir -p target/lecture
java -jar target/request-tracing.jar 2>&1 | tee target/lecture/orders.log
```

```sh
mkdir -p target/lecture
java -jar target/request-tracing.jar --spring.profiles.active=stock 2>&1 | tee target/lecture/stock.log
```

## 한 서버에서 요청 로그 찾기

```sh
curl -si http://127.0.0.1:28931/orders/41
curl -si http://127.0.0.1:28931/orders/42
```

41번 주문은 HTTP 200과 `accepted`를 반환합니다. 42번 주문은 배송지가 비어 있는 예제로 HTTP 422를 반환합니다. 두 응답에서 서로 다른 `X-Request-Id` 값을 얻습니다. 주문 서버 로그에서 42번 응답의 값을 찾으면 주문 접수, 확인, 배송지 누락 메시지에 같은 `requestId`가 붙어 있습니다.

`RequestIdFilterTest`는 한 테스트 스레드에서 실패한 요청과 다음 요청을 연달아 처리합니다. 두 요청 안에서 헤더와 MDC가 일치하는지, 필터에서 나온 뒤 MDC의 요청 ID가 비었는지 확인합니다.

## 주문 서버와 재고 서버의 호출 연결하기

```sh
curl -si 'http://127.0.0.1:28931/orders/43/stock?traced=false'
curl -si http://127.0.0.1:28931/orders/43/stock
curl -si http://127.0.0.1:28931/orders/44/stock
```

43번 재고 조회는 재고 서버가 HTTP 503을 반환하도록 정해 둔 예제입니다. 주문 서버는 두 요청 모두 HTTP 502로 응답합니다. `traced=false`에서는 주문 서버와 재고 서버의 `traceId`가 다릅니다. 다음 요청에서는 스프링이 제공한 빌더로 만든 클라이언트가 `traceparent` 헤더를 보내므로 두 로그의 `traceId`가 같습니다. 두 서버는 요청 ID를 각자 만듭니다. 44번 재고 조회는 HTTP 200과 `in stock`을 반환합니다.

[로컬 Zipkin](http://127.0.0.1:29411/zipkin/)에서 추적을 조회합니다. 주문 서버 로그에서 두 번째 43번 요청의 전체 `traceId`를 복사해 추적을 찾으면 주문 수신, 주문 서버의 재고 호출, 재고 서버 수신 구간을 확인할 수 있습니다. 수집에 시간이 걸리면 잠시 뒤 다시 조회합니다. 예제 설정은 실습 요청의 샘플링 확률을 1로 지정합니다.

## 영상의 터미널 명령

두 서버를 실행한 상태에서 새 터미널을 열고 프로젝트 폴더에서 다음 명령을 실행합니다.

```sh
./lecture.sh local
./lecture.sh plain
./lecture.sh traced
```

`local`은 주문 두 건에 대한 응답과 해당 요청 ID가 붙은 로그를 보여 줍니다. `plain`과 `traced`는 각각 추적 헤더가 전파되지 않은 요청과 전파된 요청을 보냅니다. 두 서버의 `requestId`와 `traceId`를 나란히 출력하므로 어느 값이 같은지 바로 확인할 수 있습니다.

필터의 정리 동작은 서버를 띄우지 않고도 테스트할 수 있습니다.

```sh
./lecture.sh check-cleanup
```

영상에서처럼 `finally` 안의 `MDC.remove("requestId")`를 잠시 빼면 테스트가 실패합니다. 이 줄을 되돌린 뒤 같은 명령을 실행하면 테스트가 통과합니다.

## 자동 확인과 종료

수동 실행을 마쳤으면 두 Java 터미널에서 `Ctrl+C`를 누르고 Zipkin을 종료합니다.

```sh
docker stop request-tracing-zipkin
```

세 포트가 비어 있으면 아래 명령으로 두 서버와 Zipkin을 띄워 자동 확인할 수 있습니다. 정상 및 실패 응답, 요청 ID, 전파 여부, Zipkin의 스팬 관계를 확인합니다. 로그와 추적 응답은 `target/verification/`에 남습니다.

```sh
python3 verify.py
```

## 파일 구성

| 파일 | 확인할 동작 |
| --- | --- |
| [RequestIdFilter.java](src/main/java/lesson/tracing/RequestIdFilter.java) | 요청 ID 생성, 응답 헤더, MDC 정리 |
| [OrderController.java](src/main/java/lesson/tracing/OrderController.java) | 주문 요청과 두 HTTP 클라이언트 비교 |
| [OrderService.java](src/main/java/lesson/tracing/OrderService.java) | 요청 하나에서 여러 로그 남기기 |
| [StockController.java](src/main/java/lesson/tracing/StockController.java) | 재고 요청, 전파 헤더 유무, 실패 응답 |
| [application.properties](src/main/resources/application.properties) | 로그 형식, 전파 형식, Zipkin 전송 설정 |
| [RequestIdFilterTest.java](src/test/java/lesson/tracing/RequestIdFilterTest.java) | 정상·예외 요청의 작업 스레드 정리 |

예제에서 사용한 조합은 SLF4J와 Logback, Micrometer Tracing과 Brave, Zipkin Reporter와 Zipkin입니다.
