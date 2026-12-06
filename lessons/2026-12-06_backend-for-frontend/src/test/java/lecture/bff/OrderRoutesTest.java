package lecture.bff;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

abstract class OrderRoutesTest {
    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper json;

    HttpResponse<String> get(String channel, String orderId) throws Exception {
        String path = "/" + channel + "/orders/" + orderId;
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + port + path))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    void expectJson(String channel, String orderId, String expected) throws Exception {
        HttpResponse<String> response = get(channel, orderId);
        assertThat(response.statusCode()).isEqualTo(200);
        JsonNode body = json.readTree(response.body());
        assertThat(body).isEqualTo(json.readTree(expected));
    }

    void expectWebOrder(String channel) throws Exception {
        expectJson(channel, "A-104", """
                {
                  "orderId": "A-104",
                  "items": ["텀블러", "필터"],
                  "status": "IN_TRANSIT",
                  "arrivesOn": "2026-12-08",
                  "shippingHistory": ["물류센터 접수", "배송 출발"]
                }
                """);
    }
}

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
                properties = "lesson.mobile-summary=false")
class OriginalOrderRoutesTest extends OrderRoutesTest {
    @Test
    void sharedApiReturnsProductAndShippingHistory() throws Exception {
        expectWebOrder("shared");
    }

    @Test
    void webApiReturnsItsOwnDetailResponse() throws Exception {
        expectWebOrder("web");
    }

    @Test
    void mobileApiReturnsOnlyTheCardFields() throws Exception {
        expectJson("mobile", "A-104", """
                {
                  "orderId": "A-104",
                  "status": "IN_TRANSIT",
                  "arrivesOn": "2026-12-08"
                }
                """);
    }

    @Test
    void missingOrderUsesTheSame404ForEveryRoute() throws Exception {
        for (String channel : new String[]{"shared", "mobile", "web"}) {
            assertThat(get(channel, "X-999").statusCode()).isEqualTo(404);
        }
    }
}

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
                properties = "lesson.mobile-summary=true")
class SummaryOrderRoutesTest extends OrderRoutesTest {
    @Test
    void mobileAddsASummaryToTheSameCard() throws Exception {
        expectJson("mobile", "A-104", """
                {
                  "orderId": "A-104",
                  "status": "IN_TRANSIT",
                  "arrivesOn": "2026-12-08",
                  "deliverySummary": "배송 중 · 12월 8일 도착 예정"
                }
                """);
    }

    @Test
    void webDetailKeepsTheSameFieldsAndValues() throws Exception {
        expectWebOrder("web");
    }

    @Test
    void mobileShowsPreparingWithoutADate() throws Exception {
        expectJson("mobile", "B-205", """
                {
                  "orderId": "B-205",
                  "status": "PREPARING",
                  "arrivesOn": null,
                  "deliverySummary": "배송 준비 중"
                }
                """);
    }

    @Test
    void mobileShowsAnUndecidedDateForAnOrderInTransit() throws Exception {
        expectJson("mobile", "C-306", """
                {
                  "orderId": "C-306",
                  "status": "IN_TRANSIT",
                  "arrivesOn": null,
                  "deliverySummary": "도착 예정일 미정"
                }
                """);
    }
}
