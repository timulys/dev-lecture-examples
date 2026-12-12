# RabbitMQ Prefetch로 작업자에게 보낼 메시지 수 조절하기

RabbitMQ에 사진 작업 번호를 넣고, 작업자가 확인 응답을 보내기 전까지 실제로 몇 건이 배달되는지 확인하는 Java 예제입니다. 이미지 파일 대신 정수 작업 번호를 보내고, 확인 응답을 보내는 순서로 작업 완료 시점을 재현합니다.

## 준비 환경

- Java 17, Docker와 Docker Compose, POSIX 셸이 필요합니다.
- 예제는 Eclipse Temurin 17.0.17, Maven Wrapper의 Maven 3.9.9, RabbitMQ 4.2.5, RabbitMQ Java Client 5.28.0으로 실행했습니다.
- Docker가 이미지를 내려받고 Maven Wrapper가 빌드 도구와 의존성을 내려받을 수 있어야 합니다.
- 브로커는 기본적으로 로컬 주소의 포트 5678에만 연결됩니다. 포트가 이미 사용 중이면 현재 셸에서 `export RABBITMQ_LESSON_PORT=5679`를 적용한 뒤 아래 명령을 실행합니다.

## 브로커 시작과 실행

```sh
docker compose up -d --wait
./mvnw -q clean verify
./demo.sh window
./demo.sh workers
./demo.sh workers-2
./demo.sh retry
./demo.sh modes
./demo.sh all
docker compose down
```

각 예제는 새 임시 클래식 큐에서 시작합니다. 작업 번호와 배달 순서, 큐에 대기하는 건수, 재전달 표시가 기대한 값과 다르면 프로그램이 오류를 냅니다. `all`은 위 예제들을 순서대로 검증합니다. 마지막으로 `docker compose down`을 실행하면 이 실습의 브로커가 종료됩니다.

| 실행 인자 | 입력과 조건 | 기대 결과 |
|---|---|---|
| `window` | 한 작업자, 프리페치 2, 작업 1~3 | 처음엔 1·2번만 배달되고 3번은 큐에서 대기합니다. 1번을 확인하면 3번이 배달됩니다. |
| `workers` | 프리페치 1, 느린 작업자가 먼저 구독, 작업 1~4 | 느린 쪽의 1번 확인을 보류하는 동안 빠른 쪽이 2·3·4번을 처리합니다. |
| `workers-2` | 같은 순서로 실행, 프리페치 2 | 느린 쪽에 1·2번이 배달됩니다. 그동안 빠른 쪽은 3·4번을 처리합니다. |
| `retry` | 첫 채널이 1번을 받고 확인 없이 닫힘 | 새 소비자가 1번을 받으며 재전달 표시가 `true`입니다. |
| `modes` | 수동 확인에 프리페치 0, 자동 확인에 프리페치 1 | 두 경우 모두 애플리케이션이 확인을 보내기 전에 1·2·3번을 받습니다. |

## 코드에서 볼 곳

- [PrefetchLesson.java](src/main/java/lesson/prefetch/PrefetchLesson.java)의 `oneWorker`는 배달 두 건이 찬 뒤 첫 확인 한 건에 다음 배달 한 건이 이어지는 흐름을 담고 있습니다.
- `twoWorkers`는 한 채널에서 두 소비자를 등록하고, 느린 쪽의 확인을 보류한 채 빠른 쪽의 배달을 하나씩 확인합니다. 배정 결과는 등록 시점과 처리 순서를 고정한 이 예제에 해당합니다.
- `redelivery`와 `acknowledgementModes`는 채널 종료 후 재전달과 확인 방식에 따라 달라지는 프리페치 적용 조건을 보여줍니다.
