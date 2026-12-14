package lesson.vary;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.apache.hc.client5.http.cache.HttpCacheContext;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.cache.CacheConfig;
import org.apache.hc.client5.http.impl.cache.CachingHttpClients;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.http.HttpHeaders;

@SpringBootApplication
public class VaryLesson {
    private static final Duration AFTER_EXPIRY = Duration.ofMillis(2100);

    enum Mode {
        FIXED(false, 60),
        VARY(true, 60),
        FRESHNESS(true, 1);

        final boolean localized;
        final int lifetimeSeconds;

        Mode(boolean localized, int lifetimeSeconds) {
            this.localized = localized;
            this.lifetimeSeconds = lifetimeSeconds;
        }
    }

    record Sample(String preference, String result, String language, String name,
                  int originCall, int statusCode, String vary, String cacheControl) {
    }

    public static void main(String[] args) throws Exception {
        var modes = args.length == 0 || "all".equals(args[0])
                ? Arrays.asList(Mode.values())
                : List.of(Mode.valueOf(args[0].toUpperCase(Locale.ROOT)));
        for (var mode : modes) {
            System.out.println(mode.name());
            for (var sample : run(mode)) {
                System.out.printf("%s | %s | %s %s | 서버 응답 번호 %d | HTTP %d | Vary %s | %s%n",
                        sample.preference(), sample.result(), sample.language(), sample.name(),
                        sample.originCall(), sample.statusCode(), sample.vary(), sample.cacheControl());
            }
        }
    }

    static List<Sample> run(Mode mode) throws Exception {
        try (var context = new SpringApplicationBuilder(VaryLesson.class)
                    .properties("server.address=127.0.0.1", "server.port=0",
                            "spring.main.banner-mode=off", "logging.level.root=OFF",
                            "lesson.localized=" + mode.localized,
                            "lesson.lifetime=" + mode.lifetimeSeconds)
                    .run();
             var client = newCachingClient()) {
            var server = (ServletWebServerApplicationContext) context;
            var url = URI.create("http://127.0.0.1:" + server.getWebServer().getPort() + "/product");
            if (mode == Mode.FRESHNESS) {
                return freshness(client, url);
            }
            return variants(client, url, mode == Mode.VARY);
        }
    }

    private static CloseableHttpClient newCachingClient() {
        return CachingHttpClients.custom()
                .setCacheConfig(CacheConfig.custom().setSharedCache(false).build())
                .disableAutomaticRetries()
                .build();
    }

    private static List<Sample> variants(CloseableHttpClient client, URI url, boolean showFallback)
            throws Exception {
        var samples = new ArrayList<Sample>();
        samples.add(send(client, url, "ko"));
        samples.add(send(client, url, "en"));
        samples.add(send(client, url, "ko"));
        if (showFallback) {
            samples.add(send(client, url, "fr"));
            samples.add(send(client, url, "fr"));
        }
        return samples;
    }

    private static List<Sample> freshness(CloseableHttpClient client, URI url) throws Exception {
        var first = send(client, url, "ko");
        Thread.sleep(AFTER_EXPIRY.toMillis());
        var second = send(client, url, "ko");
        return List.of(first, second);
    }

    private static Sample send(CloseableHttpClient client, URI url, String preference)
            throws Exception {
        var request = new HttpGet(url);
        request.setHeader(HttpHeaders.ACCEPT_LANGUAGE, preference);
        var cacheContext = HttpCacheContext.create();
        return client.execute(request, cacheContext, response -> new Sample(
                preference, cacheContext.getCacheResponseStatus().name(),
                response.getHeader(HttpHeaders.CONTENT_LANGUAGE).getValue(),
                EntityUtils.toString(response.getEntity()),
                Integer.parseInt(response.getHeader(ProductController.ORIGIN_CALL).getValue()),
                response.getCode(),
                response.containsHeader(HttpHeaders.VARY)
                        ? response.getHeader(HttpHeaders.VARY).getValue() : "(없음)",
                response.getHeader(HttpHeaders.CACHE_CONTROL).getValue()));
    }
}
