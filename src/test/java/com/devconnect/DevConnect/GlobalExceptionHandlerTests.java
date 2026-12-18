package com.devconnect.DevConnect;

import com.devconnect.DevConnect.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTests {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void unexpectedFailuresReturnAGenericMessageAndUtcTimestamp() {
        var response = handler.handleException(new IllegalStateException("private internal detail"),
                new MockHttpServletRequest("GET", "/api/v1/developers"));
        assertThat(response.getStatusCode().value()).isEqualTo(500);
        assertThat(response.getBody().getMessage()).isEqualTo("Something went wrong. Please try again later");
        assertThat(response.getBody().getMessage()).doesNotContain("private internal detail");
        assertThat(response.getBody().getPath()).isEqualTo("/api/v1/developers");
        assertThat(response.getBody().getTimestamp()).isNotNull();
    }

    @Test
    void frameworkErrorsRetainTheirStatusAndAllowHeader() {
        var exception = new HttpRequestMethodNotSupportedException("DELETE", List.of("GET", "POST"));
        var response = handler.handleException(exception, new MockHttpServletRequest("DELETE", "/api/v1/developers"));
        assertThat(response.getStatusCode().value()).isEqualTo(405);
        assertThat(response.getHeaders().getFirst("Allow")).contains("GET", "POST");
        assertThat(response.getBody().getError()).isEqualTo("Method Not Allowed");
    }
}
