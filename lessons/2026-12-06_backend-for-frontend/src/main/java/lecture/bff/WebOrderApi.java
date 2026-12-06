package lecture.bff;

import java.time.LocalDate;
import java.util.List;
import lecture.bff.OrderService.Order;
import lecture.bff.ShippingService.Shipment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class WebOrderApi {
    private final OrderService orders;
    private final ShippingService shipping;

    WebOrderApi(OrderService orders, ShippingService shipping) {
        this.orders = orders;
        this.shipping = shipping;
    }

    @GetMapping("/web/orders/{orderId}")
    WebOrder get(@PathVariable String orderId) {
        Order order = orders.require(orderId);
        Shipment shipment = shipping.forOrder(order.id());
        return new WebOrder(
                order.id(), order.items(), shipment.status(),
                shipment.arrivesOn(), shipment.history());
    }

    record WebOrder(
            String orderId,
            List<String> items,
            String status,
            LocalDate arrivesOn,
            List<String> shippingHistory
    ) {}
}
