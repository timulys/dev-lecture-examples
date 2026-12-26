package lesson.tracing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Profile("!stock")
@RestController
class OrderController {
    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final OrderService orders;
    private final RestClient tracedClient;
    private final RestClient plainClient;

    OrderController(OrderService orders, RestClient.Builder builder,
                    @Value("${demo.stock-base-url}") String stockUrl) {
        this.orders = orders;
        this.tracedClient = builder.baseUrl(stockUrl).build();
        this.plainClient = RestClient.builder().baseUrl(stockUrl).build();
    }

    @GetMapping("/orders/{id}")
    String show(@PathVariable long id) {
        log.info("order request={}", id);
        orders.checkLocal(id);
        return "accepted";
    }

    @GetMapping("/orders/{id}/stock")
    String stock(@PathVariable long id,
                 @RequestParam(defaultValue = "true") boolean traced) {
        log.info("stock lookup for order={}", id);
        RestClient client = traced ? tracedClient : plainClient;
        try {
            return client.get().uri("/stock/{id}", id)
                    .retrieve().body(String.class);
        } catch (RestClientResponseException ex) {
            log.warn("stock returned status={} for order={}",
                    ex.getStatusCode().value(), id);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
        }
    }
}
