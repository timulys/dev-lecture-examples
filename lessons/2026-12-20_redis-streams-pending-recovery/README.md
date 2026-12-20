# Redis Streams에서 완료 확인이 끊긴 작업 다시 가져오기

사진의 작은 미리보기 파일을 만드는 예제입니다. 실제 Redis Streams에 작업 한 건을 넣은 뒤 정상 완료, 파일 작성 전 중단, 파일 작성 후 확인 전 중단을 각각 실행합니다.

## 준비

- Java 17 이상과 실행 중인 Docker가 필요합니다.
- Maven Wrapper가 Maven과 의존 라이브러리를 내려받습니다. Redis Docker 이미지가 없으면 첫 실행에서 내려받습니다.
- 검증 환경은 Temurin 17.0.17, Maven 3.9.9, Lettuce 6.8.1.RELEASE와 Redis 7.4.7 Alpine 컨테이너입니다.
- 스크립트는 `target/` 빌드 결과를 지운 뒤 새로 빌드하고, 루프백 임시 포트에 Redis를 띄웁니다. 실행을 마치면 생성한 컨테이너를 종료합니다.

## 실행

프로젝트 루트에서 세 사례를 한 번에 확인합니다.

```sh
./run.sh verify
```

세 사례의 Redis 응답과 PNG 파일을 자바 코드가 검사합니다. 한 사례만 보려면 다음 명령 중 필요한 것을 사용합니다.

```sh
./run.sh normal
./run.sh recover
./run.sh duplicate
```

## 결과 읽기

| 사례 | 처음 배달 | 다른 작업자의 새 읽기 | 회수 뒤 상태 | 마지막 완료 확인 |
| --- | --- | --- | --- | --- |
| `normal` | `1-0`, 워커 A, 대기 1 | 해당 없음 | 해당 없음 | `ack=1 pending=0 stream=1` |
| `recover` | `1-0`, 워커 A, 대기 1 | 0건 | `1-0`, 워커 B, 배달 2회 | `ack=1 pending=0 stream=1` |
| `duplicate` | `1-0`, 워커 A, 대기 1 | 0건 | `1-0`, 워커 B, 배달 2회 | `ack=1 pending=0 stream=1` |

- `normal`은 워커 A가 파일을 만들고 완료를 알립니다. 스트림에는 원래 작업이 남아서 `stream=1`입니다.
- `recover`는 워커 A의 연결을 파일 작성 전에 닫습니다. 메시지는 대기 목록에 남고 워커 B가 새 작업만 읽으면 0건입니다. 60초를 기다린 항목을 찾는 회수는 0건입니다. 이어서 마지막 배달 뒤 1초가 지난 것을 확인하고 1초 기준으로 회수하면 워커 B가 같은 ID를 받습니다.
- `duplicate`에서는 워커 A가 파일을 만든 뒤 완료를 알리기 전에 연결을 닫습니다. 워커 B도 같은 작업을 수행합니다. 실행 횟수는 2회이며 두 번 모두 같은 내용의 `1-0.png`를 같은 경로에 씁니다. 최종 파일 수는 1개입니다.

결과 PNG는 `target/demo-output/<사례>/1-0.png`에 생깁니다. 파란색 입력 이미지를 코드에서 만들고, 파일이 가로·세로 2픽셀의 PNG인지 검사합니다. 다른 작업자의 연결을 별도로 열되, 각각의 작업자 프로세스를 강제로 종료하는 재현 대신 사례별 시점에 연결을 닫습니다.

## 코드 위치

| 파일 | 역할 |
| --- | --- |
| `src/main/java/lesson/redisstreams/StreamQueue.java` | 스트림 추가, 그룹 생성, 새 읽기, 대기 목록 조회, 회수, 완료 확인 |
| `src/main/java/lesson/redisstreams/RedisStreamsLesson.java` | 사례 실행과 Redis 응답 및 파일 검사 |
| `src/main/java/lesson/redisstreams/Thumbnail.java` | 미리보기 작성과 같은 경로의 파일 덮어쓰기 |
