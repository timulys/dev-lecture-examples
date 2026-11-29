import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public class TimeZoneLesson {
    static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");

    static String display() {
        // slide:display:start
        Instant sent = Instant.parse("2024-01-15T12:00:00Z");
        ZoneId seoulZone = ZoneId.of("Asia/Seoul");
        ZoneId berlinZone = ZoneId.of("Europe/Berlin");
        ZonedDateTime seoul = sent.atZone(seoulZone);
        ZonedDateTime berlin = sent.atZone(berlinZone);
        boolean sameMoment = seoul.toInstant().equals(berlin.toInstant());
        // slide:display:end
        return lines(seoul, berlin, sameMoment);
    }

    static String regions() {
        // slide:regions:start
        Instant summer = Instant.parse("2024-07-15T12:00:00Z");
        ZoneId berlin = ZoneId.of("Europe/Berlin");
        ZoneOffset fixed = ZoneOffset.of("+01:00");
        ZonedDateTime regional = summer.atZone(berlin);
        ZonedDateTime fixedTime = summer.atZone(fixed);
        // slide:regions:end
        return lines(regional, fixedTime);
    }

    static String normal() {
        // slide:normal:start
        LocalDateTime requested = LocalDateTime.of(2024, 2, 15, 14, 0);
        ZoneId berlin = ZoneId.of("Europe/Berlin");
        var offsets = berlin.getRules().getValidOffsets(requested);
        ZonedDateTime booking = requested.atZone(berlin);
        Instant start = booking.toInstant();
        // slide:normal:end
        return lines(offsets, booking, start);
    }

    static String gap() {
        // slide:gap:start
        LocalDateTime requested = LocalDateTime.of(2024, 3, 31, 2, 30);
        ZoneId berlin = ZoneId.of("Europe/Berlin");
        var offsets = berlin.getRules().getValidOffsets(requested);
        ZonedDateTime adjusted = requested.atZone(berlin);
        // slide:gap:end
        return lines(requested, offsets, adjusted, adjusted.toInstant());
    }

    // slide:policy:start
    static ZonedDateTime requireUnique(LocalDateTime local, ZoneId zone) {
        var offsets = zone.getRules().getValidOffsets(local);
        if (offsets.isEmpty()) {
            throw new IllegalArgumentException("존재하지 않는 시각입니다.");
        }
        if (offsets.size() > 1) {
            throw new IllegalArgumentException("오프셋을 선택해 주세요.");
        }
        return local.atZone(zone);
    }
    // slide:policy:end

    static String policy() {
        var spring = LocalDateTime.of(2024, 3, 31, 2, 30);
        var autumn = LocalDateTime.of(2024, 10, 27, 2, 30);
        var normal = LocalDateTime.of(2024, 2, 15, 14, 0);
        return lines(uniqueResult(spring), uniqueResult(autumn), requireUnique(normal, BERLIN));
    }

    private static String uniqueResult(LocalDateTime requested) {
        try {
            return requireUnique(requested, BERLIN).toString();
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    static String overlap() {
        // slide:overlap:start
        LocalDateTime requested = LocalDateTime.of(2024, 10, 27, 2, 30);
        ZoneId berlin = ZoneId.of("Europe/Berlin");
        var offsets = berlin.getRules().getValidOffsets(requested);
        ZonedDateTime first = requested.atZone(berlin);
        ZonedDateTime second = first.withLaterOffsetAtOverlap();
        // slide:overlap:end
        return lines(offsets, first, first.toInstant(), second, second.toInstant());
    }

    static String strict() {
        // slide:strict:start
        LocalDateTime requested = LocalDateTime.of(2024, 10, 27, 2, 30);
        ZoneId berlin = ZoneId.of("Europe/Berlin");
        ZoneOffset selected = ZoneOffset.of("+01:00");
        ZonedDateTime booking = ZonedDateTime.ofStrict(requested, selected, berlin);
        String invalidResult;
        try {
            ZonedDateTime.ofStrict(requested, ZoneOffset.of("+03:00"), berlin);
            invalidResult = "승인";
        } catch (DateTimeException e) {
            invalidResult = e.getClass().getSimpleName();
        }
        // slide:strict:end
        return lines(booking, booking.toInstant(), invalidResult);
    }

    static String calendarDay() {
        // slide:day:start
        ZonedDateTime sent = ZonedDateTime.of(2024, 3, 30, 9, 0, 0, 0, BERLIN);
        ZonedDateTime tomorrow = sent.plusDays(1);
        Duration elapsed = Duration.between(sent.toInstant(), tomorrow.toInstant());
        // slide:day:end
        return lines(sent, tomorrow, elapsed.toHours());
    }

    static String elapsedHours() {
        // slide:hours:start
        ZonedDateTime sent = ZonedDateTime.of(2024, 3, 30, 9, 0, 0, 0, BERLIN);
        ZonedDateTime after24Hours = sent.plusHours(24);
        Duration elapsed = Duration.between(sent.toInstant(), after24Hours.toInstant());
        // slide:hours:end
        return lines(sent, after24Hours, elapsed.toHours());
    }

    static String expiration() {
        // slide:expiration:start
        Instant issued = Instant.parse("2024-03-30T08:00:00Z");
        Instant expires = issued.plus(Duration.ofHours(24));
        ZonedDateTime berlinDisplay = expires.atZone(BERLIN);
        // slide:expiration:end
        return lines(issued, expires, berlinDisplay);
    }

    public static void main(String[] args) {
        Map<String, Supplier<String>> demos = new LinkedHashMap<>();
        demos.put("display", TimeZoneLesson::display);
        demos.put("regions", TimeZoneLesson::regions);
        demos.put("normal", TimeZoneLesson::normal);
        demos.put("gap", TimeZoneLesson::gap);
        demos.put("policy", TimeZoneLesson::policy);
        demos.put("overlap", TimeZoneLesson::overlap);
        demos.put("strict", TimeZoneLesson::strict);
        demos.put("day", TimeZoneLesson::calendarDay);
        demos.put("hours", TimeZoneLesson::elapsedHours);
        demos.put("expiration", TimeZoneLesson::expiration);

        if (args.length != 1) {
            throw new IllegalArgumentException("실행할 예제 이름을 하나 지정해 주세요.");
        }
        if (args[0].equals("demo")) {
            demos.forEach((name, action) -> {
                System.out.println("[" + name + "]");
                System.out.println(action.get());
            });
            return;
        }
        var action = demos.get(args[0]);
        if (action == null) {
            throw new IllegalArgumentException("등록되지 않은 예제 이름입니다.");
        }
        System.out.println(action.get());
    }

    private static String lines(Object... values) {
        var output = new StringBuilder();
        for (Object value : values) {
            if (!output.isEmpty()) {
                output.append(System.lineSeparator());
            }
            output.append(value);
        }
        return output.toString();
    }
}
