package lesson.urlencoding;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.web.util.UriComponentsBuilder;

final class SearchUrls {
    private SearchUrls() {}

    static URI concatenate(String base, String keyword) {
        return URI.create(base + "/search?q=" + keyword);
    }

    static URI encodeValue(String base, String keyword) {
        return UriComponentsBuilder.fromUriString(base)
                .path("/search")
                .queryParam("q", "{keyword}")
                .encode()
                .buildAndExpand(keyword)
                .toUri();
    }

    static URI formValue(String base, String keyword) {
        String encoded = URLEncoder.encode(keyword, StandardCharsets.UTF_8);
        return URI.create(base + "/search?q=" + encoded);
    }
}
