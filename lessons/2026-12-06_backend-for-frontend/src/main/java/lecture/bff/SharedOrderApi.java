package lecture.bff;

import java.time.LocalDate;
import java.util.List;
import lecture.bff.OrderService.Order;
import lecture.bff.ShippingService.Shipment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SharedOrderApi {
    private final OrderService orders;
    private final ShippingService shipping;

    SharedOrderApi(OrderService orders, ShippingService shipping) {
        this.orders = orders;
        this.shipping = shipping;
    }

    @GetMapping("/shared/orders/{orderId}")
    SharedOrder get(@PathVariable String orderId) {
        Order order = orders.require(orderId);
        Shipment shipment = shipping.forOrder(order.id());
        return new SharedOrder(
                order.id(), order.items(), shipment.status(),
                shipment.arrivesOn(), shipment.history());
    }

    record SharedOrder(
            String orderId,
            List<String> items,
            String status,
            LocalDate arrivesOn,
            List<String> shippingHistory
    ) {}
}
