package lesson.tracing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Profile("!stock")
@Service
class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    void checkLocal(long orderId) {
        log.info("checking order={}", orderId);
        if (orderId == 42) {
            log.warn("delivery address missing for order={}", orderId);
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY);
        }
        log.info("order accepted={}", orderId);
    }
}
