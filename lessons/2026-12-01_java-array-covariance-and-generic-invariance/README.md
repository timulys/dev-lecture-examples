# 자바 배열과 제네릭의 타입 규칙

문자열 배열에 정수를 넣을 때와 제네릭 리스트를 다른 타입에 대입할 때, 자바가 각각 어느 줄에서 값을 막는지 살펴봅니다. 이어서 여러 숫자 리스트에서 값을 읽고 다른 리스트에 붙이는 메서드를 실행합니다.

## 준비

JDK 21과 셸이 필요합니다. macOS나 Linux에서 이 폴더를 연 뒤 실행합니다. `JAVA_HOME`을 설정했다면 실행 스크립트는 해당 JDK의 `java`와 `javac`를 사용합니다. Maven, Gradle과 외부 라이브러리는 필요하지 않습니다. 예제는 Zulu OpenJDK 21.0.7에서 확인했습니다.

## 정상 실행

| 명령 | 확인할 결과 |
| --- | --- |
| `./run.sh array` | `ArrayStoreException`을 잡아 출력한 뒤, 이름 배열은 `[민지, 준호]`, 새 객체 배열은 `[민지, 7]`로 출력합니다. |
| `./run.sh read` | 정수 목록의 합계는 `5.0`, 실수 목록의 합계는 `4.0`입니다. |
| `./run.sh write` | 숫자 목록은 `[1.5, 3]`, 객체 목록은 `[메모, 3]`이 됩니다. |
| `./run.sh copy` | 원본은 `[2, 3]`이고, 받는 목록에는 기존 값 뒤에 원소가 추가되어 `[1.5, 2, 3]`이 됩니다. |

복사 예제는 서로 다른 두 리스트를 사용합니다. 받는 리스트는 `add`를 지원하는 `ArrayList`입니다.

## 컴파일 오류 확인

아래 명령은 각각 의도한 오류를 보여주고 종료 코드 1을 반환합니다.

| 명령 | 자바가 막는 줄 |
| --- | --- |
| `./run.sh bad-list` | `List<String>`을 `List<Object>` 변수에 대입 |
| `./run.sh bad-extends` | `List<? extends Number>`에 정수 추가 |
| `./run.sh bad-super` | `List<? super Integer>`에서 꺼낸 값을 `Integer` 변수에 대입 |
| `./run.sh bad-copy` | `List<Number>`의 값을 `List<Integer>`에 붙이는 메서드 호출 |

`./run.sh test`를 실행하면 배열 저장 실패 뒤의 값, 정상 실행 결과, 빈 목록 처리, 의도한 컴파일 오류 네 건을 검사합니다. 성공하면 마지막 줄에 `의도한 컴파일 실패 네 건 확인`이 표시됩니다.

## 파일 위치

- [TypeRules.java](src/main/java/lecture/TypeRules.java)에서 영상에 나오는 배열 예제와 읽기, 쓰기, 복사 메서드를 확인할 수 있습니다.
- [compile-errors/](compile-errors/)에는 컴파일이 실패하는 파일이 있습니다. 정상 예제와 분리해 두었습니다.
- [TypeRulesTest.java](src/test/java/lecture/TypeRulesTest.java)는 결과와 실패 후 상태를 검사합니다.
