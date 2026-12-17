package lesson.events;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;

record Message(String id, String source, String type, JsonNode data) {
    static Message read(JsonNode body) {
        String version = requiredText(body, "specversion");
        if (!"1.0".equals(version)) {
            throw Rejected.bad("Unsupported specversion");
        }
        String id = requiredText(body, "id");
        String source = requiredText(body, "source");
        String type = requiredText(body, "type");
        checkSource(source);
        JsonNode data = body.path("data");
        if (!data.isObject()) {
            throw Rejected.bad("This lesson requires object data");
        }
        return new Message(id, source, type, data);
    }

    static String requiredText(JsonNode object, String name) {
        JsonNode field = object.path(name);
        if (!field.isTextual() || field.textValue().isBlank()) {
            throw Rejected.bad("Expected non-blank text: " + name);
        }
        return field.textValue();
    }

    private static void checkSource(String source) {
        try {
            URI.create(source);
        } catch (IllegalArgumentException invalid) {
            throw Rejected.bad("Invalid source URI reference");
        }
    }
}
