package lesson.events;

import org.springframework.http.HttpStatus;

final class Rejected extends RuntimeException {
    private final HttpStatus status;

    private Rejected(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    static Rejected bad(String message) {
        return new Rejected(HttpStatus.BAD_REQUEST, message);
    }

    static Rejected unknownType() {
        return new Rejected(HttpStatus.UNPROCESSABLE_ENTITY, "Unsupported event type");
    }

    HttpStatus status() {
        return status;
    }
}
