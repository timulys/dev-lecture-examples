# JWKS로 JWT 서명을 검증하고 키를 교체하는 원리

발급 서버가 공개한 키로 Spring 주문 API가 JWT를 검증하는 예제입니다. 실행할 때 테스트가 로컬 발급 서버와 Spring Boot 주문 서버를 각각 임시 포트에서 시작합니다. 발급 서버는 테스트용 RSA 키를 새로 만들고 공개 키만 HTTP로 제공합니다.

## 실행 환경

JDK 17과 Maven 의존성을 받을 인터넷 연결이 필요합니다. Maven Wrapper는 Maven 3.9.9를 사용합니다. 프로젝트는 Spring Boot 3.5.16과 Spring Security 6.5.11을 사용합니다. 서버 두 대가 모두 이 컴퓨터에서 실행되므로 외부 로그인 서비스나 데이터베이스는 필요 없습니다.

```sh
./mvnw clean test
```

## 장면별 실행

| 확인할 동작 | 명령 |
|---|---|
| 주문·결제용 토큰의 요청 결과 | `./mvnw -q -Dtest=JwksLessonTest#verifyRequests test` |
| 목록에서 공개 키 고르기 | `./mvnw -q -Dtest=JwksLessonTest#inspectKeySet test` |
| 키 교체 전후 비교 | `./mvnw -q -Dtest=JwksLessonTest#rotateKeys test` |

`verifyRequests`는 주문 API용 토큰으로 `GET /orders`를 호출해 `200 orders for minji`를 확인합니다. 결제 API용 토큰, 만료된 토큰, 사용 대상이나 만료 시각이 없는 토큰, 토큰을 보내지 않은 요청은 각각 `401`을 받습니다.

`inspectKeySet`은 `GET /jwks`로 받은 키 목록의 두 항목이 공개 키인지 확인합니다. 토큰 헤더의 `kid=orders-v2`로 버전 2 공개 키를 찾은 뒤 실제 주문 요청이 `200`으로 끝나는지 검사합니다.

`rotateKeys`는 두 공개 키를 함께 공개한 상태에서 이전 토큰과 새 토큰의 주문 요청이 각각 `200`으로 끝나는지 확인합니다. 이어서 새 공개 키만 목록에 둡니다. 새로 만든 디코더가 목록을 읽으면 새 토큰은 통과하고 이전 토큰은 거절됩니다.

## 소스 위치

- [OrdersApplication.java](src/main/java/lesson/jwks/OrdersApplication.java)에서 인증을 통과한 토큰의 사용자 식별자를 주문 API 응답에 넣습니다.
- [OrdersSecurity.java](src/main/java/lesson/jwks/OrdersSecurity.java)에서 공개 키 목록의 주소와 허용하는 서명 방식을 지정합니다. 발급자, 사용 대상, 만료 시각도 검사합니다.
- [LessonIssuer.java](src/test/java/lesson/jwks/LessonIssuer.java)에서 토큰에 서명하고 공개 키 목록을 제공합니다.
- [JwksLessonTest.java](src/test/java/lesson/jwks/JwksLessonTest.java)에서 HTTP 응답 코드와 키 교체 결과를 확인합니다.

발급 서버는 테스트가 시작될 때 메모리에 키를 만들고, 주문 서버와 발급 서버 사이의 요청은 루프백 주소를 사용합니다. 실행 방법은 선택 사항입니다. 강의에서도 각 결과와 이유를 설명합니다.
