package lesson.urlencoding;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import lesson.urlencoding.SearchController.LabelEcho;
import lesson.urlencoding.SearchController.SearchEcho;
import org.springframework.core.SpringVersion;

public final class UrlEncodingDemo {
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3)).build();
    private final ObjectMapper json = new ObjectMapper();
    private final String base;

    private UrlEncodingDemo(String base) {
        this.base = base;
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 2) {
            throw new IllegalArgumentException("Usage: demo [first|plus|ampersand|twice|path|verify] [port]");
        }
        String mode = args.length == 0 ? "verify" : args[0];
        int port = args.length == 2 ? Integer.parseInt(args[1]) : 28941;
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Port must be between 1 and 65535");
        }

        UrlEncodingDemo demo = new UrlEncodingDemo("http://127.0.0.1:" + port);
        System.out.println("Java " + Runtime.version() + " · Spring Framework " + SpringVersion.getVersion());
        switch (mode) {
            case "first" -> demo.first();
            case "plus" -> demo.plus();
            case "ampersand" -> demo.ampersand();
            case "twice" -> demo.twice();
            case "path" -> demo.path();
            case "verify" -> demo.verify();
            default -> throw new IllegalArgumentException("Unknown mode: " + mode);
        }
    }

    private void first() throws Exception {
        String input = "C++ 입문";
        URI joined = SearchUrls.concatenate(base, "C++%20%EC%9E%85%EB%AC%B8");
        URI encoded = SearchUrls.encodeValue(base, input);
        search("직접 붙인 쿼리", joined, "q=C++%20%EC%9E%85%EB%AC%B8", "C   입문", "q");
        search("원본 값을 인코딩한 쿼리", encoded, "q=C%2B%2B%20%EC%9E%85%EB%AC%B8", input, "q");
    }

    private void plus() throws Exception {
        search("플러스를 그대로 전송", SearchUrls.concatenate(base, "C++"), "q=C++", "C  ", "q");
        search("플러스를 인코딩해 전송", SearchUrls.encodeValue(base, "C++"), "q=C%2B%2B", "C++", "q");
        search("폼 값 인코딩", SearchUrls.formValue(base, "C++ 입문"),
                "q=C%2B%2B+%EC%9E%85%EB%AC%B8", "C++ 입문", "q");
    }

    private void ampersand() throws Exception {
        search("앰퍼샌드를 그대로 전송", SearchUrls.concatenate(base, "R&D"), "q=R&D", "R", "D", "q");
        search("앰퍼샌드를 인코딩해 전송", SearchUrls.encodeValue(base, "R&D"), "q=R%26D", "R&D", "q");
    }

    private void twice() throws Exception {
        search("이미 인코딩한 값을 다시 인코딩", SearchUrls.encodeValue(base, "C%2B%2B"),
                "q=C%252B%252B", "C%2B%2B", "q");
        search("문자 그대로의 퍼센트", SearchUrls.encodeValue(base, "50%"), "q=50%25", "50%", "q");
    }

    private void path() throws Exception {
        URI uri = URI.create(base + "/labels/C++");
        LabelEcho expected = new LabelEcho("/labels/C++", "C++");
        check("경로에 있는 플러스", uri, LabelEcho.class, expected);
    }

    private void verify() throws Exception {
        first();
        plus();
        ampersand();
        twice();
        path();
        search("빈 검색어", URI.create(base + "/search?q="), "q=", "", "q");
        search("검색어 이름 없음", URI.create(base + "/search"), null, null);
        System.out.println("PASS: 12 HTTP cases");
    }

    private void search(String title, URI uri, String raw, String keyword, String... keys) throws Exception {
        check(title, uri, SearchEcho.class, new SearchEcho(raw, keyword, Arrays.asList(keys)));
    }

    private <T> void check(String title, URI uri, Class<T> type, T expected) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(5)).GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new AssertionError("Expected HTTP 200 for %s but received %d".formatted(uri, response.statusCode()));
        }
        T observed = json.readValue(response.body(), type);
        if (!Objects.equals(expected, observed)) {
            throw new AssertionError("%s: expected %s but got %s".formatted(uri, expected, observed));
        }
        System.out.println(title);
        System.out.println("GET " + uri.toASCIIString().substring(base.length()));
        System.out.println(response.body());
        if (observed instanceof SearchEcho echo && echo.keyword() != null) {
            System.out.println("공백 표시: " + echo.keyword().replace(" ", "·"));
        }
        System.out.println();
    }
}
