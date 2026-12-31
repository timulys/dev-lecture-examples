# 아파치 스파크로 주문 데이터 나누어 집계하기

창고 A와 B가 보낸 주문 CSV를 Spark DataFrame으로 읽어 배송 완료 상품 수량을 지역별로 합산합니다. 필터와 합산의 실행 계획을 비교하고, 배송 완료를 취소로 바꾸면 어떤 행이 남는지 확인할 수 있습니다.

## 실행 환경

- JDK 17과 macOS 또는 Linux에서 실행할 수 있는 셸이 필요합니다. 검증에는 macOS ARM64의 Temurin 17.0.17을 사용했습니다.
- Spark 4.1.2와 Maven 3.9.9를 사용합니다. Maven Wrapper가 Maven과 라이브러리를 내려받으므로 처음 실행할 때 인터넷 연결이 필요합니다.
- 예제는 한 컴퓨터에서 Spark의 작업 스레드 두 개를 쓰는 `local[2]`로 실행합니다. 별도 Spark 클러스터나 데이터베이스는 필요하지 않습니다.

## 테스트와 예제 실행

이 README가 있는 폴더에서 실행합니다.

```sh
./mvnw -v
./mvnw -B -ntp clean test
./mvnw -q compile exec:java -Dlesson.mode=plan
./mvnw -q compile exec:java -Dlesson.mode=preview
./mvnw -q compile exec:java -Dlesson.mode=summary
./mvnw -q compile exec:java -Dlesson.mode=cancelled
```

| 모드 | 출력에서 확인할 내용 |
|------|-----------------------|
| `plan` | 지역별 집계의 실행 계획과 `PLAN_ONLY` |
| `preview` | `Exchange`가 없는 필터 계획과 `east=2`, `east=5`, `west=1`, `west=4` |
| `summary` | `partial_sum`과 `Exchange hashpartitioning`이 있는 계획, `east=7`, `west=5` |
| `cancelled` | 취소 조건으로 계산한 합계 `east=9`, `west=7` |

Spark가 네이티브 Hadoop 라이브러리를 사용할 수 없다는 경고를 출력하면 Java 구현으로 파일을 읽습니다. 실행 계획의 열 식별 번호와 파일의 절대 경로는 컴퓨터나 실행에 따라 달라집니다.

## 입력과 소스

- [OrderReport.java](src/main/java/lesson/spark/OrderReport.java)에서 Spark 실행 환경과 CSV 스키마를 만들고 필터, 지역별 집계, 결과 요청을 연결합니다.
- [창고 A CSV](src/main/resources/orders/warehouse-a.csv)와 [창고 B CSV](src/main/resources/orders/warehouse-b.csv)는 각각 세 건의 주문을 담고 있습니다. 첫 줄은 머리글입니다.
- [OrderReportTest.java](src/test/java/lesson/spark/OrderReportTest.java)는 Partition과 입력 파일의 관계, 필터 결과와 집계 결과, 계획 출력과 실제 계산의 차이를 확인합니다.
