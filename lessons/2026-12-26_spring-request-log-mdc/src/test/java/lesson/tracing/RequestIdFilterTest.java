package lesson.tracing;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequestIdFilterTest {
    private final RequestIdFilter filter = new RequestIdFilter();

    @Test
    void normalAndFailedRequestsCleanTheSameThread() throws Exception {
        var failed = new MockHttpServletResponse();
        assertThatThrownBy(() -> filter.doFilter(
                new MockHttpServletRequest(), failed, (request, response) -> {
                    assertThat(MDC.get("requestId"))
                            .isEqualTo(failed.getHeader("X-Request-Id"));
                    throw new ServletException("order failed");
                })).isInstanceOf(ServletException.class);
        assertThat(MDC.get("requestId")).isNull();

        var next = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest(), next, (request, response) -> {
            assertThat(MDC.get("requestId"))
                    .isEqualTo(next.getHeader("X-Request-Id"))
                    .isNotEqualTo(failed.getHeader("X-Request-Id"));
        });
        assertThat(MDC.get("requestId")).isNull();
    }
}
