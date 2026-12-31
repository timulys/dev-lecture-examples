# 개발지식 강의 예제

개발자 팀의 개발지식 강의에서 사용하는 자바·스프링 샘플 코드입니다.

강의별 폴더에서 영상에 나온 코드를 확인하고 직접 실행할 수 있습니다. 각 강의의 README에는 필요한 도구와 버전, 실행 명령, 예상 결과, 주요 소스 파일을 안내합니다. 코드를 실행하지 않고 영상을 보셔도 설명을 따라갈 수 있도록 구성합니다.

## 강의 목록

- [아파치 스파크로 주문 데이터 나누어 집계하기](lessons/2026-12-31_apache-spark-dataframe-basics/README.md) · Java 17 · Apache Spark 4.1.2

- [URL 퍼센트 인코딩으로 검색어의 공백과 플러스 기호 전달하기](lessons/2026-12-28_url-percent-encoding-query-parameters/README.md) · Java 17 · Spring Boot 3.5.16
- [스프링 로그에 요청 ID를 붙여 오류가 난 요청 찾기](lessons/2026-12-26_spring-request-log-mdc/README.md) · Java 17 · Spring Boot 3.5.16 · Zipkin 3.5.1
- [Redis Streams에서 완료 확인이 끊긴 작업 다시 가져오기](lessons/2026-12-20_redis-streams-pending-recovery/README.md) · Java 17 · Redis 7.4.7
- [RabbitMQ Prefetch로 작업자에게 보낼 메시지 수 조절하기](lessons/2026-12-12_rabbitmq-consumer-prefetch/README.md) · Java 17 · RabbitMQ 4.2.5
- [AWS KMS 봉투 암호화로 파일과 데이터 키를 보호하는 원리](lessons/2026-12-11_aws-kms-envelope-encryption/README.md) · Java 17 · AWS SDK 2.60.4
- [JWKS로 JWT 서명을 검증하고 키를 교체하는 원리](lessons/2026-12-09_jwks-jwt-signature-verification/README.md) · Java 17 · Spring Boot 3.5.16
- [추상 팩토리 패턴으로 보고서 형식별 구성 요소 묶기](lessons/2026-12-08_abstract-factory-report-formats/README.md) · Java 17
- [BFF 패턴으로 모바일과 웹 API 응답 나누기](lessons/2026-12-06_backend-for-frontend/README.md) · Java 17 · Spring Boot 3.5.9
- [자바 List.subList와 리스트 뷰의 동작 원리](lessons/2026-12-05_java-sublist-views/README.md) · Java 21
- [자바 BitSet의 동작 원리와 좌석 조건 검색](lessons/2026-12-04_java-bitset-seat-selection/README.md) · Java 17
- [슬라이딩 윈도로 연속 구간의 합과 길이 구하기](lessons/2026-12-03_sliding-window-contiguous-ranges/README.md) · Java 17
- [자바 배열과 제네릭의 타입 규칙](lessons/2026-12-01_java-array-covariance-and-generic-invariance/README.md) · Java 21
- [스프링 ApplicationContext 계층으로 공통 빈과 모듈별 빈 관리하기](lessons/2026-12-01_spring-application-context-hierarchy/README.md) · Java 21 · Spring Framework 6.2.19
- [자바 Instant와 ZonedDateTime으로 시간대와 서머타임 다루기](lessons/2026-11-29_java-zoned-datetime-dst/README.md) · Java 21
- [자바 TreeMap과 NavigableMap의 동작 원리와 범위 검색](lessons/2026-11-28_java-treemap-navigablemap/README.md) · Java 21
- [스트랭글러 피그 패턴으로 기존 기능을 점진적으로 교체하기](lessons/2026-11-27_strangler-fig-pattern/README.md) · Java 17 · Spring Boot 3.5.8
- [결과 타입으로 성공과 실패를 표현하는 자바 설계](lessons/2026-11-26_java-result-types/README.md) · Java 21

## 폴더 구성

강의 코드는 `lessons/YYYY-MM-DD_english-topic/`에 보관합니다. 날짜 뒤에는 `java-result-types`처럼 영어 주제명을 씁니다. 강의에 여러 예제가 있으면 해당 프로젝트 안에서 예제별로 구분합니다. 실행 방법은 선택한 강의 폴더의 README를 참고해 주세요.

영상에서 사용한 버전은 안내된 커밋 링크로 확인할 수 있습니다.
