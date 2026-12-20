package com.worldcupticket.ms_users.exception;

import java.time.Instant;
import java.util.List;
import java.util.ArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Punto único de traducción excepción → respuesta HTTP.
 *
 * Todas las respuestas de error siguen RFC 9457 (Problem Details,
 * Content-Type: application/problem+json):
 *
 * <pre>
 * {
 *   "type": "about:blank",
 *   "title": "Not Found",
 *   "status": 404,
 *   "detail": "User with id '99' was not found",
 *   "instance": "/api/users/me",
 *   "code": "RESOURCE_NOT_FOUND",
 *   "timestamp": "2026-11-03T20:15:30.123Z"
 * }
 * </pre>
 *
 * Extiende {@link ResponseEntityExceptionHandler} para que los errores propios de
 * Spring MVC (JSON mal formado, método no soportado, ruta inexistente, parámetro
 * de tipo incorrecto, etc.) salgan con su status correcto y el mismo formato.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ---- Errores propios del dominio ----
    // 4xx: el cliente pidió algo inválido. Es esperable → debug, sin stack.
    // 5xx: falló algo nuestro → error, con stack y su "Caused by".

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> handleApiException(ApiException ex) {
        if (ex.getStatus().is5xxServerError()) {
            log.error("Server error [{}]: {}", ex.getCode(), ex.getMessage(), ex);
        } else {
            log.debug("Business error [{}]: {}", ex.getCode(), ex.getMessage());
        }
        return build(ex.getStatus(), ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler(TooManyLoginAttemptsException.class)
    public ResponseEntity<ProblemDetail> handleTooManyLoginAttempts(TooManyLoginAttemptsException ex) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfterSeconds()))
                .body(problem(HttpStatus.TOO_MANY_REQUESTS, ex.getCode(), ex.getMessage()));
    }

    // ---- Seguridad (llegan acá desde ProblemDetailsSecurityHandler) ----

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleAuthentication(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(problem(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", ex.getMessage()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "You do not have permission to access this resource");
    }

    // ---- Base de datos ----
    // Red de seguridad para constraints (ej. email UNIQUE) cuando dos registros
    // simultáneos pasan el chequeo previo. El detalle de la DB no se expone.

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Data integrity violation: {}", ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, "DATA_INTEGRITY_VIOLATION", "The request conflicts with existing data");
    }

    // ---- Red de seguridad: cualquier cosa no prevista es un 500 ----
    // Se loguea con stack trace, pero al cliente nunca se le expone el detalle interno.

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred");
    }

    // ---- Validación (@Valid): 400 con la lista de campos inválidos ----

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldViolation> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldViolation(error.getField(), error.getDefaultMessage()))
                .toList();

        ProblemDetail problem = ex.getBody();
        problem.setDetail("The request contains invalid fields");
        problem.setProperty("errors", errors);
        addCommonProperties(problem, "VALIDATION_FAILED");
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /**
     * Mismo resultado para la validación de parámetros que no son un objeto con campos:
     * un body que es una lista (List<@Valid X>), o un @PathVariable con @Min. Spring
     * reporta esos casos con otra excepción, pero el cliente recibe el mismo formato.
     */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldViolation> errors = new ArrayList<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            String param = result.getMethodParameter().getParameterName();
            String path = result.getContainerIndex() != null ? param + "[" + result.getContainerIndex() + "]" : param;

            if (result instanceof ParameterErrors parameterErrors) {
                // Un elemento de la lista con campos inválidos: "sectors[1].capacity".
                for (FieldError fieldError : parameterErrors.getFieldErrors()) {
                    errors.add(new FieldViolation(path + "." + fieldError.getField(), fieldError.getDefaultMessage()));
                }
            } else {
                // Una regla sobre el parámetro entero, ej. @NotEmpty sobre la lista.
                for (MessageSourceResolvable error : result.getResolvableErrors()) {
                    errors.add(new FieldViolation(path, error.getDefaultMessage()));
                }
            }
        }

        ProblemDetail problem = ex.getBody();
        problem.setDetail("The request contains invalid fields");
        problem.setProperty("errors", errors);
        addCommonProperties(problem, "VALIDATION_FAILED");
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /** Un campo inválido, ej. field = "items[0].quantity", message = "must be greater than 0". */
    public record FieldViolation(String field, String message) {}

    // ---- Los errores de Spring MVC también llevan "code" y "timestamp" ----

    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        // Si el handler ya le puso un code específico (ej. VALIDATION_FAILED), se respeta.
        if (body instanceof ProblemDetail problem && !hasCode(problem)) {
            addCommonProperties(problem, codeFor(statusCode));
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    // ---- Helpers ----

    private static ResponseEntity<ProblemDetail> build(HttpStatus status, String code, String detail) {
        return ResponseEntity.status(status).body(problem(status, code, detail));
    }

    private static ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        addCommonProperties(problem, code);
        return problem;
    }

    private static void addCommonProperties(ProblemDetail problem, String code) {
        problem.setProperty("code", code);
        problem.setProperty("timestamp", Instant.now());
    }

    private static boolean hasCode(ProblemDetail problem) {
        return problem.getProperties() != null && problem.getProperties().containsKey("code");
    }

    private static String codeFor(HttpStatusCode statusCode) {
        HttpStatus status = HttpStatus.resolve(statusCode.value());
        return status != null ? status.name() : "HTTP_" + statusCode.value();
    }
}
