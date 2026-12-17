package lesson.events;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
final class EventController {
    private final EventReceiver receiver;

    EventController(EventReceiver receiver) {
        this.receiver = receiver;
    }

    @PostMapping(path = "/events", consumes = "application/cloudevents+json")
    Receipt receive(@RequestBody JsonNode body) {
        return receiver.accept(Message.read(body));
    }

    @ExceptionHandler(Rejected.class)
    ResponseEntity<Map<String, String>> rejected(Rejected error) {
        return ResponseEntity.status(error.status())
            .body(Map.of("error", error.getMessage()));
    }
}
