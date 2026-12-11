# AWS KMS 봉투 암호화

주문 내역 파일을 Java에서 암호화해 디스크에 보관하고, 파일을 열 때 암호화된 데이터 키를 먼저 복호화합니다. 키를 못 받는 경우와 키를 받았어도 파일 인증에 실패하는 경우를 각각 살펴봅니다.

예제는 AWS SDK for Java의 KMS 요청·응답 타입을 사용합니다. 테스트에서는 프로세스 안의 `LocalKms`가 키를 만들고 보호하는 역할을 맡습니다. AWS 계정이나 자격 증명 없이 Java의 실제 AES-GCM 암호화, 파일 저장, 복원, 인증 실패를 확인할 수 있습니다. 로컬 대역에 쓰는 KMS 키는 실행 중에만 메모리에 존재합니다.

## 실행 환경

- JDK 17. Eclipse Temurin 17.0.17에서 확인했습니다.
- Maven Wrapper가 Apache Maven 3.9.9를 사용합니다. 첫 실행 때 Maven과 의존성을 내려받을 수 있어야 합니다.
- AWS SDK for Java 2.60.4, JUnit 5.13.4를 사용합니다.

프로젝트 폴더에서 실행합니다.

```sh
./mvnw clean test
```

테스트 4개가 통과합니다. Windows에서는 같은 옵션을 `mvnw.cmd`에 전달합니다.

| 비교할 동작 | 출력에서 확인할 내용 |
|-------------|----------------------|
| 주문 파일 한 건 저장·복원 | `stored: format, wrappedKey, nonce, ciphertext`, `round trip: matched original 30 bytes` |
| 다른 파일 식별자로 복원 요청 | `wrong object ID: rejected before data key returned`, `original object ID: restored from the same envelope` |
| 파일 암호문 복사본의 비트 변경 | `modified ciphertext: data key returned, GCM rejected`, `original envelope: restored` |
| 5,000바이트를 두 번 암호화 | `5000 bytes: both envelopes restored`, `same input: different wrapped keys and ciphertext` |

하나의 장면을 볼 때는 해당 테스트만 실행할 수 있습니다.

```sh
./mvnw -q -Dtest=EnvelopeLessonTest#roundTrip test
./mvnw -q -Dtest=EnvelopeLessonTest#contextMismatch test
./mvnw -q -Dtest=EnvelopeLessonTest#damagedCiphertext test
./mvnw -q -Dtest=EnvelopeLessonTest#largeFileAndFreshDataKey test
```

## 코드 위치

- 주문 내역과 식별자를 넣어 결과를 비교하는 코드는 [EnvelopeLessonTest.java](src/test/java/lesson/envelope/EnvelopeLessonTest.java)에 있습니다. 입력은 [orders.csv](src/test/resources/orders.csv)입니다.
- [KmsDataKeys.java](src/main/java/lesson/envelope/KmsDataKeys.java)는 데이터 키 생성과 복호화에 필요한 KMS 요청을 만듭니다.
- [EnvelopeFiles.java](src/main/java/lesson/envelope/EnvelopeFiles.java)는 [AesGcm.java](src/main/java/lesson/envelope/AesGcm.java), [Envelope.java](src/main/java/lesson/envelope/Envelope.java)와 함께 파일을 암호화하고 저장하거나 복원합니다.
- [LocalKms.java](src/test/java/lesson/envelope/LocalKms.java)는 테스트 동안만 사용할 키와 응답을 만듭니다.

테스트는 봉투를 JUnit 임시 디렉터리에 씁니다. 봉투 포맷과 파일을 한꺼번에 읽는 구현은 강의용입니다. 운영에서 애플리케이션 암호화가 필요하다면 메시지 포맷과 키 관리를 제공하는 [AWS Encryption SDK](https://docs.aws.amazon.com/encryption-sdk/latest/developer-guide/introduction.html)를 검토할 수 있습니다.
