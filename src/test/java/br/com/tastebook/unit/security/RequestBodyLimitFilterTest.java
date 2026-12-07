package br.com.tastebook.unit.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.tastebook.RequestBodyLimitFilter;
import br.com.tastebook.RequestBodyLimitFilter.LimitedBodyRequest;
import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestBodyLimitFilterTest {

    private static final int LIMIT = RequestBodyLimitFilter.MAX_BODY_BYTES;

    private final RequestBodyLimitFilter filter = new RequestBodyLimitFilter();

    @Test
    void declaredLengthAboveLimitIsRejectedBeforeTheChain() throws Exception {
        MockHttpServletRequest request = requestWithBody(new byte[LIMIT + 1]);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(413);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getContentAsString()).contains("\"status\":413");
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void bodyWithinLimitReachesTheChain() throws Exception {
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(requestWithBody(new byte[LIMIT]), new MockHttpServletResponse(), chain);

        assertThat(chain.getRequest()).isInstanceOf(LimitedBodyRequest.class);
    }

    @Test
    void streamWithoutDeclaredLengthStopsWhenPassingTheLimit() {
        LimitedBodyRequest request = new LimitedBodyRequest(requestWithBody(new byte[LIMIT + 1]), LIMIT);

        assertThatThrownBy(() -> request.getInputStream().readAllBytes())
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getType())
                .isEqualTo(ErrorType.CONTENT_TOO_LARGE);
    }

    @Test
    void jsonConverterKeepsTheLimitErrorAsCause() {
        String json = "{\"name\":\"" + "x".repeat(LIMIT) + "\"}";
        LimitedBodyRequest request = new LimitedBodyRequest(
                requestWithBody(json.getBytes(StandardCharsets.UTF_8)), LIMIT);

        assertThatThrownBy(() -> new JacksonJsonHttpMessageConverter()
                .read(Map.class, new ServletServerHttpRequest(request)))
                .isInstanceOf(HttpMessageNotReadableException.class)
                .hasRootCauseInstanceOf(ApiException.class);
    }

    private MockHttpServletRequest requestWithBody(byte[] body) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/me");
        request.setContentType("application/json");
        request.setContent(body);
        return request;
    }

}
