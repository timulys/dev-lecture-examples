package lesson.events;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashSet;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
final class EventReceiver {
    record EventKey(String source, String id) {}

    private final Set<EventKey> processed = new HashSet<>();
    private int count;

    synchronized Receipt accept(Message event) {
        EventKey key = new EventKey(event.source(), event.id());
        if (processed.contains(key)) {
            return new Receipt("duplicate", "none", count);
        }
        String handler = dispatch(event);
        processed.add(key);
        count++;
        return new Receipt("processed", handler, count);
    }

    private String dispatch(Message event) {
        return switch (event.type()) {
            case "shop.order.created" -> orderNotice(event.data());
            case "shop.payment.completed" -> paymentNotice(event.data());
            default -> throw Rejected.unknownType();
        };
    }

    private String orderNotice(JsonNode data) {
        Message.requiredText(data, "orderId");
        return "order-notice";
    }

    private String paymentNotice(JsonNode data) {
        Message.requiredText(data, "paymentId");
        JsonNode amount = data.path("amount");
        if (!amount.isIntegralNumber() || !amount.canConvertToInt() || amount.intValue() <= 0) {
            throw Rejected.bad("Expected a positive integer amount");
        }
        return "payment-notice";
    }
}
