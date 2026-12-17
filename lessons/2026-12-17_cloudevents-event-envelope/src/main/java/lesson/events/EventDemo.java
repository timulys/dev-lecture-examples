package lesson.events;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;

final class EventDemo {
    private static final String CONTENT_TYPE = "application/cloudevents+json";
    private static final ObjectMapper JSON = new ObjectMapper();

    static void run() throws Exception {
        try (var context = new SpringApplicationBuilder(CloudEventsLesson.class)
            .run("--server.port=0", "--logging.level.root=WARN", "--spring.main.banner-mode=off")) {
            var server = (ServletWebServerApplicationContext) context;
            var endpoint = URI.create("http://127.0.0.1:" + server.getWebServer().getPort() + "/events");
            var client = HttpClient.newHttpClient();

            send(client, endpoint, "order", "order.json");
            send(client, endpoint, "payment", "payment.json");
            send(client, endpoint, "order-replay", "order.json");
            send(client, endpoint, "payment-invalid", "payment-invalid.json");
            send(client, endpoint, "payment-repaired", "payment-repaired.json");
        }
    }

    static String fixture(String name) throws Exception {
        try (var input = Objects.requireNonNull(EventDemo.class.getResourceAsStream("/events/" + name))) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void send(HttpClient client, URI endpoint, String label, String file)
        throws Exception {
        var request = HttpRequest.newBuilder(endpoint)
            .header("Content-Type", CONTENT_TYPE)
            .POST(HttpRequest.BodyPublishers.ofString(fixture(file)))
            .build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        var body = JSON.readTree(response.body());
        if (response.statusCode() == 200) {
            System.out.printf("%s | %d | %s | %s | %d%n", label, response.statusCode(),
                body.path("status").asText(), body.path("handler").asText(),
                body.path("processedCount").asInt());
        } else {
            System.out.printf("%s | %d | %s%n", label, response.statusCode(),
                body.path("error").asText());
        }
    }
}
