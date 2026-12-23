package br.com.tastebook.exception;

import jakarta.validation.ConstraintViolationException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.jspecify.annotations.Nullable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final int ERRORS_MAX = 20;
    private static final String DATA_EXCEPTION_CLASS = "22";
    private static final Set<String> INVALID_VALUE_STATES = Set.of("23502", "23514");

    @ExceptionHandler(ApiException.class)
    public ProblemDetail handleApiException(ApiException ex) {
        ErrorType type = ex.getType();
        log.warn("Erro de negócio tratado: type={} message={}", type, ex.getMessage());
        return problem(type.getStatus(), type.getTitle(), ex.getMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(violation ->
                addError(errors, violation.getPropertyPath().toString(), violation.getMessage()));
        log.warn("Parâmetros inválidos: {}", errors);
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, ErrorType.BAD_REQUEST.getTitle(), "Parâmetros inválidos");
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        log.warn("Acesso negado: {}", ex.getMessage());
        return problem(HttpStatus.FORBIDDEN, ErrorType.FORBIDDEN.getTitle(), "Você não tem permissão para esta ação");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Violação de integridade no banco: type={} sqlState={} constraint={}",
                ex.getMostSpecificCause().getClass().getSimpleName(), sqlState(ex), constraintName(ex));
        if (isInvalidData(ex)) {
            return problem(HttpStatus.BAD_REQUEST, ErrorType.BAD_REQUEST.getTitle(), "Dados inválidos");
        }
        return problem(HttpStatus.CONFLICT, ErrorType.CONFLICT.getTitle(), "A operação conflita com dados existentes");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Erro inesperado", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno", "Ocorreu um erro inesperado");
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ApiException cause = findApiException(ex);
        if (cause == null) {
            return super.handleHttpMessageNotReadable(ex, headers, status, request);
        }
        ProblemDetail problem = handleApiException(cause);
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> addError(errors, error.getField(), error.getDefaultMessage()));
        log.warn("Corpo da requisição inválido: {}", errors);
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, ErrorType.BAD_REQUEST.getTitle(), "Campos inválidos");
        problem.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(problem);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        log.warn("Requisição recusada pelo Spring MVC: status={} type={}",
                statusCode.value(), ex.getClass().getSimpleName());
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }

    private static @Nullable ApiException findApiException(Throwable ex) {
        for (Throwable current = ex; current != null; current = current.getCause()) {
            if (current instanceof ApiException apiException) {
                return apiException;
            }
        }
        return null;
    }

    private static void addError(Map<String, String> errors, String field, @Nullable String message) {
        if (errors.size() < ERRORS_MAX) {
            errors.putIfAbsent(field, message);
        }
    }

    private static boolean isInvalidData(DataIntegrityViolationException ex) {
        String state = sqlState(ex);
        return state != null
                && (state.startsWith(DATA_EXCEPTION_CLASS) || INVALID_VALUE_STATES.contains(state));
    }

    private static @Nullable String sqlState(DataIntegrityViolationException ex) {
        return ex.getMostSpecificCause() instanceof SQLException cause ? cause.getSQLState() : null;
    }

    private static @Nullable String constraintName(Throwable ex) {
        for (Throwable current = ex; current != null; current = current.getCause()) {
            if (current instanceof org.hibernate.exception.ConstraintViolationException violation) {
                return violation.getConstraintName();
            }
        }
        return null;
    }

    private ProblemDetail problem(HttpStatusCode status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }

}
