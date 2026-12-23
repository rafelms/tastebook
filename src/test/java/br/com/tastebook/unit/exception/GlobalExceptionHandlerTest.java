package br.com.tastebook.unit.exception;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.exception.GlobalExceptionHandler;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.context.request.ServletWebRequest;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void apiExceptionUsesStatusAndTitleOfItsTypeAndKeepsServiceMessage() {
        ProblemDetail problem = handler.handleApiException(
                new ApiException(ErrorType.RESOURCE_NOT_FOUND, "Restaurante não encontrado"));

        assertThat(problem.getStatus()).isEqualTo(404);
        assertThat(problem.getTitle()).isEqualTo("Recurso não encontrado");
        assertThat(problem.getDetail()).isEqualTo("Restaurante não encontrado");
    }

    @Test
    void businessRuleViolationReturns422() {
        ProblemDetail problem = handler.handleApiException(
                new ApiException(ErrorType.BUSINESS_RULE, "Nota do prato deve estar entre 0 e 10"));

        assertThat(problem.getStatus()).isEqualTo(422);
    }

    @Test
    void accessDeniedReturns403WithoutInternalDetails() {
        ProblemDetail problem = handler.handleAccessDenied(new AccessDeniedException("regra interna"));

        assertThat(problem.getStatus()).isEqualTo(403);
        assertThat(problem.getDetail()).doesNotContain("regra interna");
    }

    @Test
    void dataIntegrityViolationReturns409WithoutDatabaseMessage() {
        ProblemDetail problem = handler.handleDataIntegrity(
                new DataIntegrityViolationException("duplicate key value violates unique constraint"));

        assertThat(problem.getStatus()).isEqualTo(409);
        assertThat(problem.getDetail()).doesNotContain("duplicate key");
    }

    @Test
    void invalidDataRejectedByTheDatabaseReturns400() {
        assertThat(statusFor("22021")).isEqualTo(400);
        assertThat(statusFor("23514")).isEqualTo(400);
        assertThat(statusFor("23502")).isEqualTo(400);
    }

    @Test
    void uniqueAndForeignKeyViolationsStayAs409() {
        assertThat(statusFor("23505")).isEqualTo(409);
        assertThat(statusFor("23503")).isEqualTo(409);
    }

    private int statusFor(String sqlState) {
        return handler.handleDataIntegrity(
                new DataIntegrityViolationException("erro", new SQLException("erro", sqlState))).getStatus();
    }

    @Test
    void unexpectedErrorReturns500WithoutInternalDetails() {
        ProblemDetail problem = handler.handleUnexpected(new IllegalStateException("NullPointer em X"));

        assertThat(problem.getStatus()).isEqualTo(500);
        assertThat(problem.getDetail()).doesNotContain("NullPointer");
    }

    @Test
    void bodyTooLargeWhileReadingJsonReturns413() throws Exception {
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException("JSON parse error",
                new ApiException(ErrorType.CONTENT_TOO_LARGE, "Corpo grande demais"), new MockHttpInputMessage(new byte[0]));

        ResponseEntity<Object> response = handler.handleException(ex, new ServletWebRequest(new MockHttpServletRequest()));

        assertThat(response.getStatusCode().value()).isEqualTo(413);
        assertThat(((ProblemDetail) response.getBody()).getDetail()).isEqualTo("Corpo grande demais");
    }

    @Test
    void malformedJsonStillReturns400() throws Exception {
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException("JSON parse error",
                new MockHttpInputMessage(new byte[0]));

        ResponseEntity<Object> response = handler.handleException(ex, new ServletWebRequest(new MockHttpServletRequest()));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
    }

}
