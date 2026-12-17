package lesson.events;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class EventHttpTest {
    private static final String STRUCTURED = "application/cloudevents+json";
    private static final ObjectMapper JSON = new ObjectMapper();

    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void routesDifferentSourcesAndSkipsAnIdenticalReplay() throws Exception {
        assertReceipt(send("order.json"), "processed", "order-notice", 1);
        assertReceipt(send("payment.json"), "processed", "payment-notice", 2);
        assertReceipt(send("order.json"), "duplicate", "none", 2);
        assertReceipt(send("payment.json"), "duplicate", "none", 2);
    }

    @Test
    void invalidAmountLeavesNoKeyOrCountBehind() throws Exception {
        assertReceipt(send("order.json"), "processed", "order-notice", 1);
        assertReceipt(send("payment.json"), "processed", "payment-notice", 2);

        var invalid = send("payment-invalid.json");
        assertThat(invalid.statusCode()).isEqualTo(400);
        assertThat(json(invalid).path("error").asText()).contains("positive integer amount");
        assertReceipt(send("order.json"), "duplicate", "none", 2);
        assertReceipt(send("payment-repaired.json"), "processed", "payment-notice", 3);
        assertReceipt(send("payment-repaired.json"), "duplicate", "none", 3);
    }

    @Test
    void rejectsAnUnknownTypeAndWrongMediaType() throws Exception {
        ObjectNode unknown = order();
        unknown.put("type", "shop.order.cancelled");
        var unsupported = send(unknown.toString(), STRUCTURED);
        assertThat(unsupported.statusCode()).isEqualTo(422);
        assertThat(json(unsupported).path("error").asText()).isEqualTo("Unsupported event type");

        var wrongMedia = send(order().toString(), "application/json");
        assertThat(wrongMedia.statusCode()).isEqualTo(415);
        assertReceipt(send("order.json"), "processed", "order-notice", 1);
    }

    @ParameterizedTest
    @MethodSource("invalidEnvelopes")
    void rejectsInvalidInputBeforeRecordingIt(String body) throws Exception {
        assertThat(send(body, STRUCTURED).statusCode()).isEqualTo(400);
        assertReceipt(send("order.json"), "processed", "order-notice", 1);
    }

    private static Stream<String> invalidEnvelopes() throws Exception {
        ObjectNode missingId = order();
        missingId.remove("id");
        ObjectNode emptyId = order().put("id", "");
        ObjectNode numericId = order().put("id", 1);
        ObjectNode nullId = order().putNull("id");
        ObjectNode badSource = order().put("source", "order service");
        ObjectNode badVersion = order().put("specversion", "1.0.2");
        ObjectNode missingData = order();
        missingData.remove("data");
        ObjectNode nullData = order().putNull("data");
        ObjectNode emptyData = order();
        emptyData.putObject("data");
        ObjectNode badOrderId = order();
        badOrderId.putObject("data").put("orderId", "");
        return Stream.of(missingId, emptyId, numericId, nullId, badSource, badVersion,
                         missingData, nullData, emptyData, badOrderId)
            .map(JsonNode::toString);
    }

    private static ObjectNode order() throws Exception {
        return (ObjectNode) JSON.readTree(EventDemo.fixture("order.json"));
    }

    private HttpResponse<String> send(String file) throws Exception {
        return send(EventDemo.fixture(file), STRUCTURED);
    }

    private HttpResponse<String> send(String body, String contentType) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/events"))
            .header("Content-Type", contentType)
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static JsonNode json(HttpResponse<String> response) throws Exception {
        return JSON.readTree(response.body());
    }

    private static void assertReceipt(HttpResponse<String> response, String status,
                                      String handler, int count) throws Exception {
        assertThat(response.statusCode()).isEqualTo(200);
        var body = json(response);
        assertThat(body.path("status").asText()).isEqualTo(status);
        assertThat(body.path("handler").asText()).isEqualTo(handler);
        assertThat(body.path("processedCount").asInt()).isEqualTo(count);
    }
}
