package lesson.jwks;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;

final class LessonIssuer implements AutoCloseable {
    static final String ISSUER = "https://login.example.test";
    static final String ORDERS = "orders-api";
    private final HttpServer server;
    private final AtomicReference<JWKSet> published =
            new AtomicReference<>(new JWKSet());

    LessonIssuer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/jwks", exchange -> {
            try (exchange) {
                var body = published.get().toString().getBytes(UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
    }

    URI jwksUri() {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/jwks");
    }

    RSAKey generate(String kid) throws JOSEException {
        return new RSAKeyGenerator(2048)
                .keyID(kid)
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256)
                .generate();
    }

    void publish(RSAKey... keys) {
        var publicKeys = Arrays.stream(keys).<JWK>map(RSAKey::toPublicJWK).toList();
        published.set(new JWKSet(publicKeys));
    }

    String issue(RSAKey signingKey, String audience, Instant expiresAt)
            throws JOSEException {
        var header = new JWSHeader.Builder(JWSAlgorithm.RS256)
                .keyID(signingKey.getKeyID())
                .build();
        var claims = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .subject("minji")
                .audience(audience)
                .expirationTime(expiresAt == null ? null : Date.from(expiresAt))
                .build();

        var token = new SignedJWT(header, claims);
        token.sign(new RSASSASigner(signingKey));
        return token.serialize();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
