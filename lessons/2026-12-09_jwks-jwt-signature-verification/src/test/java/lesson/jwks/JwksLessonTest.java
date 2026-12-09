package lesson.jwks;

import static java.time.temporal.ChronoUnit.MINUTES;
import static lesson.jwks.LessonIssuer.ISSUER;
import static lesson.jwks.LessonIssuer.ORDERS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.main.banner-mode=off", "logging.level.root=WARN"})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class JwksLessonTest {
    private static final LessonIssuer issuer = startIssuer();
    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    private int apiPort;

    @DynamicPropertySource
    static void settings(DynamicPropertyRegistry registry) {
        registry.add("lesson.token.jwks-uri", () -> issuer.jwksUri().toString());
        registry.add("lesson.token.issuer", () -> ISSUER);
        registry.add("lesson.token.audience", () -> ORDERS);
    }

    @AfterAll
    static void stopIssuer() {
        issuer.close();
    }

    @Test
    void verifyRequests() throws Exception {
        var key = issuer.generate("orders-v1");
        issuer.publish(key);
        var expiresAt = Instant.now().plus(5, MINUTES);
        var ordersToken = issuer.issue(key, ORDERS, expiresAt);
        var billingToken = issuer.issue(key, "billing-api", expiresAt);
        var expiredToken = issuer.issue(key, ORDERS, Instant.now().minus(5, MINUTES));

        var accepted = requestOrders(ordersToken);
        assertThat(accepted.statusCode()).isEqualTo(200);
        assertThat(accepted.body()).isEqualTo("orders for minji");
        System.out.println("orders-api -> " + accepted.statusCode() + " " + accepted.body());

        expectUnauthorized("billing-api", billingToken);
        expectUnauthorized("expired", expiredToken);
        expectUnauthorized("missing aud", issuer.issue(key, null, expiresAt));
        expectUnauthorized("missing exp", issuer.issue(key, ORDERS, null));
        expectUnauthorized("no bearer token", null);
    }

    @Test
    void rotateKeys() throws Exception {
        var oldKey = issuer.generate("orders-v1");
        var newKey = issuer.generate("orders-v2");
        var expiresAt = Instant.now().plus(5, MINUTES);

        issuer.publish(oldKey);
        var oldToken = issuer.issue(oldKey, ORDERS, expiresAt);
        expectOk("old token, old JWKS", oldToken);

        issuer.publish(oldKey, newKey);
        var newToken = issuer.issue(newKey, ORDERS, expiresAt);
        expectOk("new token, overlap JWKS", newToken);
        expectOk("old token, overlap JWKS", oldToken);

        issuer.publish(newKey);
        var settings = new OrdersSecurity.TokenSettings(issuer.jwksUri(), ISSUER, ORDERS);
        var freshDecoder = new OrdersSecurity().ordersDecoder(settings);
        assertThat(freshDecoder.decode(newToken).getSubject()).isEqualTo("minji");
        assertThatThrownBy(() -> freshDecoder.decode(oldToken))
                .isInstanceOf(JwtException.class);
        System.out.println("fresh decoder, new JWKS -> new accepted, old rejected");
    }

    @Test
    void inspectKeySet() throws Exception {
        var oldKey = issuer.generate("orders-v1");
        var newKey = issuer.generate("orders-v2");
        issuer.publish(oldKey, newKey);
        var token = issuer.issue(newKey, ORDERS, Instant.now().plus(5, MINUTES));

        var request = HttpRequest.newBuilder(issuer.jwksUri()).GET().build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        var keySet = JWKSet.parse(response.body());
        var keyId = SignedJWT.parse(token).getHeader().getKeyID();
        var publicKey = keySet.getKeyByKeyId(keyId);

        assertThat(keySet.getKeys())
                .extracting(key -> key.getKeyID())
                .containsExactly("orders-v1", "orders-v2");
        assertThat(keySet.getKeys()).allSatisfy(key ->
                assertThat(key.isPrivate()).isFalse());
        assertThat(publicKey).isEqualTo(newKey.toPublicJWK());
        System.out.println("GET /jwks -> 200, public keys: orders-v1, orders-v2");
        System.out.println("kid=" + keyId + " -> selected " + publicKey.getKeyID());
        expectOk("selected public key", token);
    }

    private HttpResponse<String> requestOrders(String token)
            throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + apiPort + "/orders"))
                .timeout(Duration.ofSeconds(5));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private void expectOk(String label, String token) throws Exception {
        var response = requestOrders(token);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("orders for minji");
        System.out.println(label + " -> " + response.statusCode());
    }

    private void expectUnauthorized(String label, String token) throws Exception {
        var response = requestOrders(token);
        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.body()).doesNotContain("orders for");
        assertThat(response.headers().firstValue("WWW-Authenticate"))
                .hasValueSatisfying(header -> assertThat(header).startsWith("Bearer"));
        System.out.println(label + " -> " + response.statusCode());
    }

    private static LessonIssuer startIssuer() {
        try {
            return new LessonIssuer();
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot start the local issuer", exception);
        }
    }
}
