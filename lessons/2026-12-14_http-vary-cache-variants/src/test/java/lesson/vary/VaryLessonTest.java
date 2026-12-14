package lesson.vary;

import org.junit.jupiter.api.Test;

import static lesson.vary.VaryLesson.Mode.FIXED;
import static lesson.vary.VaryLesson.Mode.FRESHNESS;
import static lesson.vary.VaryLesson.Mode.VARY;
import static org.assertj.core.api.Assertions.assertThat;

class VaryLessonTest {
    @Test
    void oneLanguageUsesSameFreshResponse() throws Exception {
        var rows = VaryLesson.run(FIXED);

        assertThat(rows).extracting(VaryLesson.Sample::name)
                .containsExactly("보온병", "보온병", "보온병");
        assertThat(rows).extracting(VaryLesson.Sample::originCall).containsExactly(1, 1, 1);
        assertThat(rows).extracting(VaryLesson.Sample::result)
                .containsExactly("CACHE_MISS", "CACHE_HIT", "CACHE_HIT");
        assertThat(rows).extracting(VaryLesson.Sample::vary).containsOnly("(없음)");
        assertThat(rows).extracting(VaryLesson.Sample::statusCode).containsOnly(200);
        assertThat(rows).extracting(VaryLesson.Sample::cacheControl).containsOnly("max-age=60");
    }

    @Test
    void languageHeaderDeterminesWhichFreshResponseCanBeUsed() throws Exception {
        var rows = VaryLesson.run(VARY);

        assertThat(rows).extracting(VaryLesson.Sample::preference)
                .containsExactly("ko", "en", "ko", "fr", "fr");
        assertThat(rows).extracting(VaryLesson.Sample::name)
                .containsExactly("보온병", "Thermos", "보온병", "보온병", "보온병");
        assertThat(rows).extracting(VaryLesson.Sample::language)
                .containsExactly("ko", "en", "ko", "ko", "ko");
        assertThat(rows).extracting(VaryLesson.Sample::originCall).containsExactly(1, 2, 1, 3, 3);
        assertThat(rows).extracting(VaryLesson.Sample::result)
                .containsExactly("CACHE_MISS", "CACHE_MISS", "CACHE_HIT", "CACHE_MISS", "CACHE_HIT");
        assertThat(rows).extracting(VaryLesson.Sample::vary).allSatisfy(
                field -> assertThat(field).isEqualToIgnoringCase("Accept-Language"));
        assertThat(rows).extracting(VaryLesson.Sample::statusCode).containsOnly(200);
        assertThat(rows).extracting(VaryLesson.Sample::cacheControl).containsOnly("max-age=60");
    }

    @Test
    void matchingLocaleFetchesAgainAfterFreshnessExpires() throws Exception {
        var rows = VaryLesson.run(FRESHNESS);

        assertThat(rows).extracting(VaryLesson.Sample::preference).containsExactly("ko", "ko");
        assertThat(rows).extracting(VaryLesson.Sample::originCall).containsExactly(1, 2);
        assertThat(rows).extracting(VaryLesson.Sample::name).containsOnly("보온병");
        assertThat(rows).extracting(VaryLesson.Sample::result).containsExactly("CACHE_MISS", "VALIDATED");
        assertThat(rows).extracting(VaryLesson.Sample::vary).allSatisfy(
                field -> assertThat(field).isEqualToIgnoringCase("Accept-Language"));
        assertThat(rows).extracting(VaryLesson.Sample::statusCode).containsOnly(200);
        assertThat(rows).extracting(VaryLesson.Sample::cacheControl).containsOnly("max-age=1");
    }
}
