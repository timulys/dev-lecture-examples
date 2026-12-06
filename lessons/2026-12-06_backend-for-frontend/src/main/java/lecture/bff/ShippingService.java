package lecture.bff;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class ShippingService {
    private static final Logger log = LoggerFactory.getLogger(ShippingService.class);

    private final Map<String, Shipment> shipments = Map.of(
            "A-104", new Shipment(
                    "IN_TRANSIT",
                    LocalDate.of(2026, 12, 8),
                    List.of("물류센터 접수", "배송 출발")),
            "B-205", new Shipment("PREPARING", null, List.of()),
            "C-306", new Shipment("IN_TRANSIT", null, List.of("배송 출발")));

    Shipment forOrder(String orderId) {
        log.info("[배송 서비스] {}", orderId);
        return shipments.get(orderId);
    }

    record Shipment(
            String status,
            LocalDate arrivesOn,
            List<String> history
    ) {}
}
