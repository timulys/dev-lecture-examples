# URL 퍼센트 인코딩으로 검색어의 공백과 플러스 기호 전달하기

같은 검색어를 여러 URL 표기로 보내고, 스프링 서버에서 쿼리 원문과 읽어 낸 값을 확인합니다. `C++ 입문`, `R&D`, 퍼센트 기호가 들어간 검색어와 경로의 플러스를 비교합니다.

## 준비

JDK 17과 Bash가 필요합니다. Maven Wrapper가 Maven 3.9.9를 내려받습니다. 예제는 Spring Boot 3.5.16을 사용합니다. 아래 명령은 프로젝트 디렉터리에서 실행합니다.

```sh
./mvnw -B clean package
```

첫 번째 터미널에서 서버를 시작합니다. 예제 서버가 여는 주소는 `127.0.0.1:28941`입니다.

```sh
java -jar target/url-encoding-lesson.jar --server.address=127.0.0.1 --server.port=28941
```

## 전체 예제 실행

같은 디렉터리에서 두 번째 터미널을 열고 클라이언트를 실행합니다.

```sh
java -jar target/url-encoding-lesson.jar demo verify
```

클라이언트는 서버에 HTTP 요청 12개를 보냅니다. 응답의 상태 코드와 쿼리 원문, 서버가 읽은 검색어, 파라미터 이름 또는 경로 값이 예상과 같은지 확인합니다. 검사가 끝나면 `PASS: 12 HTTP cases`가 출력됩니다. 출력의 가운데 점은 검색어에 들어 있는 공백 한 칸을 표시합니다.

## 장면별 실행

위 명령에서 `verify` 자리에 아래 모드 이름을 넣으면 해당 장면의 요청만 실행합니다.

| 모드 | 볼 수 있는 결과 |
| --- | --- |
| `first` | 같은 의도였던 `C++ 입문`이 주소 표기에 따라 `C···입문`과 `C++·입문`으로 각각 들어옵니다. |
| `plus` | `q=C++`와 `q=C%2B%2B`의 차이, 폼 인코더가 공백을 `+`로 적는 경우를 보여 줍니다. |
| `ampersand` | `q=R&D`는 항목 두 개로 읽힙니다. `q=R%26D`는 검색어 하나를 전달합니다. |
| `twice` | 이미 인코딩한 값을 빌더에 넘기면 `q=C%252B%252B`를 전송합니다. 원본의 퍼센트 기호가 들어 있는 `50%`도 함께 비교합니다. |
| `path` | 경로 `/labels/C++`에서 읽은 값은 `C++`입니다. |

다른 포트를 쓸 때는 서버의 `--server.port`를 바꾸고, 클라이언트 명령에서 모드 이름 뒤에 같은 포트 번호를 적습니다. 실습이 끝나면 서버를 실행한 터미널에서 `Ctrl+C`를 누릅니다.

## 코드에서 볼 곳

| 파일 | 역할 |
| --- | --- |
| [SearchUrls.java](src/main/java/lesson/urlencoding/SearchUrls.java) | 문자열을 바로 붙인 주소, 템플릿으로 만든 주소, 폼 값으로 인코딩한 주소를 만듭니다. |
| [SearchController.java](src/main/java/lesson/urlencoding/SearchController.java) | 쿼리 원문과 읽어 낸 값, 경로에서 꺼낸 값을 응답에 넣습니다. |
| [UrlEncodingDemo.java](src/main/java/lesson/urlencoding/UrlEncodingDemo.java) | 서버에 실제 요청을 보내고 응답을 검증합니다. |
| [UrlEncodingApplication.java](src/main/java/lesson/urlencoding/UrlEncodingApplication.java) | 서버를 시작하거나 `demo` 인자에 맞춰 클라이언트를 실행합니다. |
