package lesson.urlencoding;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SearchController {
    @GetMapping("/search")
    SearchEcho search(
            @RequestParam(name = "q", required = false) String keyword,
            HttpServletRequest request) {
        List<String> keys = request.getParameterMap().keySet().stream().sorted().toList();
        return new SearchEcho(request.getQueryString(), keyword, keys);
    }

    @GetMapping("/labels/{label}")
    LabelEcho label(@PathVariable("label") String label, HttpServletRequest request) {
        return new LabelEcho(request.getRequestURI(), label);
    }

    public record SearchEcho(String rawQuery, String keyword, List<String> keys) {}
    public record LabelEcho(String requestPath, String label) {}
}
