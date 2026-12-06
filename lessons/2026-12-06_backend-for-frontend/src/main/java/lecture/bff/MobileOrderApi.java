package lecture.bff;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import lecture.bff.OrderService.Order;
import lecture.bff.ShippingService.Shipment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class MobileOrderApi {
    private static final DateTimeFormatter DISPLAY_DATE =
            DateTimeFormatter.ofPattern("M월 d일", Locale.KOREAN);

    private final OrderService orders;
    private final ShippingService shipping;
    private final boolean showSummary;

    MobileOrderApi(OrderService orders, ShippingService shipping,
                   @Value("${lesson.mobile-summary:false}") boolean showSummary) {
        this.orders = orders;
        this.shipping = shipping;
        this.showSummary = showSummary;
    }

    @GetMapping("/mobile/orders/{orderId}")
    MobileOrder get(@PathVariable String orderId) {
        Order order = orders.require(orderId);
        Shipment shipment = shipping.forOrder(order.id());
        String summary = showSummary ? deliverySummary(shipment) : null;
        return new MobileOrder(
                order.id(), shipment.status(), shipment.arrivesOn(), summary);
    }

    private String deliverySummary(Shipment shipment) {
        if ("PREPARING".equals(shipment.status())) {
            return "배송 준비 중";
        }
        if (shipment.arrivesOn() == null) {
            return "도착 예정일 미정";
        }
        String date = shipment.arrivesOn().format(DISPLAY_DATE);
        return "배송 중 · " + date + " 도착 예정";
    }

    record MobileOrder(
            String orderId,
            String status,
            LocalDate arrivesOn,
            @JsonInclude(JsonInclude.Include.NON_NULL) String deliverySummary
    ) {}
}
