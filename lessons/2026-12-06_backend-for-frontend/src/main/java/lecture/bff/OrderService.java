package lecture.bff;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final Map<String, Order> orders = Map.of(
            "A-104", new Order("A-104", List.of("텀블러", "필터")),
            "B-205", new Order("B-205", List.of("머그컵")),
            "C-306", new Order("C-306", List.of("드리퍼")));

    Order require(String orderId) {
        log.info("[주문 서비스] {}", orderId);
        Order order = orders.get(orderId);
        if (order == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "주문 없음");
        }
        return order;
    }

    record Order(String id, List<String> items) {}
}
