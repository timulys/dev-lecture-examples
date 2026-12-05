# 자바 List.subList와 리스트 뷰의 동작 원리

작업 목록 `[접수, 검토, 제작, 검수, 발송]`에서 가운데 세 건을 골라 봅니다. 원본 구간을 가리키는 부분 목록, 원소를 담을 자리를 새로 만든 리스트, 작업 상태를 값으로 옮겨 둔 목록이 어떻게 다른지 실행으로 확인합니다.

## 준비

JDK 21과 POSIX 셸이 필요합니다. macOS의 Zulu OpenJDK 21.0.7에서 확인했습니다. `JAVA_HOME`이 설정되어 있으면 그 경로의 자바를 쓰고, 비어 있으면 경로에 등록된 `java`와 `javac`를 사용합니다. 컴파일 결과는 임시 폴더에 쓰고 실행이 끝나면 정리합니다.

## 실행

프로젝트 폴더에서 다음 명령을 실행합니다.

```sh
./run.sh preview
./run.sh range
./run.sh replace
./run.sh clear
./run.sh invalidate
./run.sh copy
./run.sh elements
./run.sh snapshot
./run.sh test
```

| 명령 | 확인할 결과 |
|---|---|
| `preview` | 부분 목록의 첫 작업을 바꾸자 원본의 두 번째 작업도 `우선 검토`입니다. |
| `range` | 가운데 세 건은 `[검토, 제작, 검수]`, 시작과 끝이 같으면 `[]`, 마지막 구간은 `[발송]`입니다. |
| `replace` | 뷰에서 교체한 `우선 검토`가 원본에 보입니다. 원본에서 `최종 검수`로 교체하면 뷰에도 보입니다. |
| `clear` | 원본에는 `[접수, 발송]`이 남고 삭제에 사용한 뷰는 비어 있습니다. |
| `invalidate` | 원본 끝에 작업을 추가한 뒤 이전 뷰의 크기를 읽으면 검증 환경의 `ArrayList`에서 `ConcurrentModificationException`이 발생합니다. 원본에서 같은 범위를 다시 고르면 가운데 세 작업을 읽을 수 있습니다. |
| `copy` | 원본 끝에 `보관`이 추가됩니다. 따로 보관한 목록에는 `[보류 검토, 제작, 검수]`가 남습니다. |
| `elements` | 리스트 두 개에 든 검토 작업은 같은 객체입니다. 복사 목록에서 완료하면 원본으로 읽어도 완료 상태가 `true`입니다. |
| `snapshot` | 현재 검토 작업의 완료 상태는 `true`이며, 앞서 보관한 완료 상태는 `false`입니다. |
| `test` | 범위, 교체, 삭제, 예외, 리스트 복사와 원소 상태 보관을 검증합니다. |

`invalidate`는 예외를 잡아 이름을 출력합니다. `List` 명세는 원본을 직접 구조 변경한 뒤 이전 뷰의 동작을 정하지 않습니다. 프로그램에서 예외 발생 여부를 기준으로 뷰를 재사용하지 않습니다.

## 파일 구성

- [ListViewLesson.java](src/main/java/lecture/ListViewLesson.java)에는 명령별 예제와 작업 데이터가 있습니다.
- [Task.java](src/main/java/lecture/Task.java)와 [TaskState.java](src/main/java/lecture/TaskState.java)는 변경할 수 있는 작업 객체와 기록할 당시의 상태 값입니다.
- [ListViewTest.java](src/test/java/lecture/ListViewTest.java)는 예상 결과, 잘못된 범위에서의 오류, 실패 뒤 원본 상태를 검사합니다.
