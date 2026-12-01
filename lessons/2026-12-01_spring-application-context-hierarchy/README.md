# 스프링 ApplicationContext 계층

도심과 섬 배송 모듈에서 공통 배송 정책을 가져옵니다. 섬 모듈에 같은 이름의 정책을 추가하면 도심의 배송 기간은 그대로이고 섬의 배송 기간만 달라집니다. 각 모듈이 어떤 빈을 찾는지 영상 화면에서도 확인할 수 있습니다.

## 준비

- JDK 21. 실행 기록은 Azul Zulu 21.0.7을 기준으로 합니다.
- macOS 또는 Linux의 셸 환경. `JAVA_HOME`을 지정하거나 `PATH`에서 JDK 21을 사용할 수 있게 설정합니다.
- Maven Wrapper가 Maven 3.9.9를 사용합니다. 처음 실행할 때는 Maven과 Spring Framework 6.2.19를 내려받을 수 있어야 합니다.

## 실행

이 README가 있는 폴더에서 실행합니다. 각 명령은 새 스프링 컨텍스트를 만들고, 사용을 마치면 닫습니다.

| 명령 | 확인할 결과 |
| --- | --- |
| `./run.sh share` | 도심과 섬은 각각 2일이며, 객체 비교 결과는 `true`입니다. |
| `./run.sh shadow` | 부모 2일, 도심 2일, 섬 4일입니다. 부모와 도심의 객체 비교는 `true`입니다. |
| `./run.sh desk` | 섬은 섬 물류센터를 반환합니다. 부모와 도심은 각각 `NoSuchBeanDefinitionException`으로 확인됩니다. |
| `./run.sh type` | 자식에서 이름만 넘기면 `배송 안내`를 반환합니다. 타입까지 지정하면 `BeanNotOfRequiredTypeException`이 발생합니다. 부모의 정책은 2일입니다. |
| `./run.sh flat` | 하나의 컨텍스트에서 이름을 골라 도심 2일, 섬 4일을 가져옵니다. |
| `./run.sh test` | 배송 기간, 객체 참조, 조회 예외, 자식 종료 후의 부모 조회를 포함한 15개 검사를 실행합니다. |

`run.sh`는 컴파일과 실행에 필요한 의존성 경로 구성을 끝낸 뒤 예제의 메인 클래스를 실행합니다. 생성 파일은 프로젝트의 `target/`에 저장됩니다.

## 코드 위치

- [ContextHierarchyLesson.java](src/main/java/lecture/ContextHierarchyLesson.java)에 빈을 등록하는 코드와 예제별 실행 흐름이 있습니다.
- [LessonChecks.java](src/main/java/lecture/LessonChecks.java)에 각 컨텍스트에서 조회한 값과 예외를 확인하는 코드가 있습니다.
- [pom.xml](pom.xml)에서 자바 버전과 스프링 의존성을 확인할 수 있습니다.

예제는 자바 프로세스 안에서 스프링 컨텍스트를 띄웁니다. 배송 기간과 물류센터명은 코드에서 정한 값입니다.
