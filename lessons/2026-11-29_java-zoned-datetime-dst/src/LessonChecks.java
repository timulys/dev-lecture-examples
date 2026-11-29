import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.zone.ZoneRulesProvider;
import java.util.List;
import java.util.Objects;

public class LessonChecks {
    private static int passed;

    public static void main(String[] args) {
        expect("display", TimeZoneLesson.display(),
                "2024-01-15T21:00+09:00[Asia/Seoul]",
                "2024-01-15T13:00+01:00[Europe/Berlin]", "true");
        expect("regions", TimeZoneLesson.regions(),
                "2024-07-15T14:00+02:00[Europe/Berlin]", "2024-07-15T13:00+01:00");
        expect("normal", TimeZoneLesson.normal(),
                "[+01:00]", "2024-02-15T14:00+01:00[Europe/Berlin]", "2024-02-15T13:00:00Z");
        expect("gap", TimeZoneLesson.gap(),
                "2024-03-31T02:30", "[]", "2024-03-31T03:30+02:00[Europe/Berlin]",
                "2024-03-31T01:30:00Z");
        expect("policy", TimeZoneLesson.policy(),
                "존재하지 않는 시각입니다.", "오프셋을 선택해 주세요.",
                "2024-02-15T14:00+01:00[Europe/Berlin]");
        expect("overlap", TimeZoneLesson.overlap(),
                "[+02:00, +01:00]", "2024-10-27T02:30+02:00[Europe/Berlin]",
                "2024-10-27T00:30:00Z", "2024-10-27T02:30+01:00[Europe/Berlin]",
                "2024-10-27T01:30:00Z");
        expect("strict", TimeZoneLesson.strict(),
                "2024-10-27T02:30+01:00[Europe/Berlin]", "2024-10-27T01:30:00Z",
                "DateTimeException");
        expect("day", TimeZoneLesson.calendarDay(),
                "2024-03-30T09:00+01:00[Europe/Berlin]",
                "2024-03-31T09:00+02:00[Europe/Berlin]", "23");
        expect("hours", TimeZoneLesson.elapsedHours(),
                "2024-03-30T09:00+01:00[Europe/Berlin]",
                "2024-03-31T10:00+02:00[Europe/Berlin]", "24");
        expect("expiration", TimeZoneLesson.expiration(),
                "2024-03-30T08:00:00Z", "2024-03-31T08:00:00Z",
                "2024-03-31T10:00+02:00[Europe/Berlin]");

        ZoneId berlin = TimeZoneLesson.BERLIN;
        var gap = LocalDateTime.of(2024, 3, 31, 2, 30);
        var overlap = LocalDateTime.of(2024, 10, 27, 2, 30);
        var first = ZonedDateTime.ofStrict(overlap, ZoneOffset.of("+02:00"), berlin);
        equal("first occurrence selected", first.toInstant(), Instant.parse("2024-10-27T00:30:00Z"));
        throwsType("strict never shifts a gap", DateTimeException.class,
                () -> ZonedDateTime.ofStrict(gap, ZoneOffset.of("+01:00"), berlin));
        equal("original local date-time after rejection", gap, LocalDateTime.parse("2024-03-31T02:30"));
        equal("fixed offset remains available", ZoneOffset.of("+01:00").getRules().getValidOffsets(gap),
                List.of(ZoneOffset.of("+01:00")));
        var autumn = ZonedDateTime.of(2024, 10, 26, 9, 0, 0, 0, berlin);
        equal("autumn next calendar day", Duration.between(autumn, autumn.plusDays(1)), Duration.ofHours(25));
        equal("autumn after 24 hours", autumn.plusHours(24).toLocalDateTime(),
                LocalDateTime.parse("2024-10-27T08:00"));
        System.out.println("JDK " + System.getProperty("java.runtime.version"));
        System.out.println("TZDB " + ZoneRulesProvider.getVersions(berlin.getId()).lastKey());
        System.out.println("PASS " + passed + " checks");
    }

    private static void expect(String name, String actual, String... expected) {
        equal(name, actual, String.join(System.lineSeparator(), expected));
    }

    private static void equal(String name, Object actual, Object expected) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(name + " expected <" + expected + ">, got <" + actual + ">");
        }
        passed++;
        System.out.println("PASS " + name);
    }

    private static void throwsType(String name, Class<? extends RuntimeException> expected, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException exception) {
            if (!expected.isInstance(exception)) {
                throw new AssertionError(name + " threw " + exception.getClass().getSimpleName(), exception);
            }
            passed++;
            System.out.println("PASS " + name);
            return;
        }
        throw new AssertionError(name + " did not throw " + expected.getSimpleName());
    }
}
