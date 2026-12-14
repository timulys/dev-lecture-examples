package lesson.vary;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import static java.util.concurrent.TimeUnit.SECONDS;

@RestController
final class ProductController {
    static final String ORIGIN_CALL = "X-Origin-Call";
    private final AtomicInteger originCalls = new AtomicInteger();
    private final boolean localized;
    private final int lifetimeSeconds;

    ProductController(@Value("${lesson.localized}") boolean localized,
                      @Value("${lesson.lifetime}") int lifetimeSeconds) {
        this.localized = localized;
        this.lifetimeSeconds = lifetimeSeconds;
    }

    @GetMapping("/product")
    ResponseEntity<String> getProduct(
            @RequestHeader(name = HttpHeaders.ACCEPT_LANGUAGE, defaultValue = "") String preference) {
        var response = ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/plain;charset=UTF-8"))
                .cacheControl(CacheControl.maxAge(lifetimeSeconds, SECONDS))
                .header(ORIGIN_CALL, Integer.toString(originCalls.incrementAndGet()));

        if (!localized) {
            return response.header(HttpHeaders.CONTENT_LANGUAGE, "ko").body("보온병");
        }

        var language = "en".equalsIgnoreCase(preference) ? "en" : "ko";
        var name = "en".equals(language) ? "Thermos" : "보온병";
        return response.varyBy(HttpHeaders.ACCEPT_LANGUAGE)
                .header(HttpHeaders.CONTENT_LANGUAGE, language)
                .body(name);
    }
}
