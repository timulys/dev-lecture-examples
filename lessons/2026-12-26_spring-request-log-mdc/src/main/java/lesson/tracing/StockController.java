package lesson.tracing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Profile("stock")
@RestController
class StockController {
    private static final Logger log = LoggerFactory.getLogger(StockController.class);

    @GetMapping("/stock/{id}")
    String read(@PathVariable long id,
                @RequestHeader(value = "traceparent", required = false)
                String traceParent) {
        log.info("stock request={} traceparentPresent={}", id, traceParent != null);
        if (id == 43) {
            log.warn("stock unavailable for order={}", id);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
        return "in stock";
    }
}
