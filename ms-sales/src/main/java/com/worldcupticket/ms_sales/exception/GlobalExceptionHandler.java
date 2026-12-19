package com.worldcupticket.ms_sales.exception;

import java.time.Instant;
import java.util.List;
import java.util.ArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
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
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;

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
 *   "detail": "Order with id '99' was not found",
 *   "instance": "/api/sales/orders/99",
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
    // 5xx: falló algo nuestro (ej. generar un PDF) → error, con stack y su "Caused by".

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> handleApiException(ApiException ex) {
        if (ex.getStatus().is5xxServerError()) {
            log.error("Server error [{}]: {}", ex.getCode(), ex.getMessage(), ex);
        } else {
            log.debug("Business error [{}]: {}", ex.getCode(), ex.getMessage());
        }
        return build(ex.getStatus(), ex.getCode(), ex.getMessage());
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

    /**
     * Bloqueo optimista sobre Stock (@Version): dos compras del mismo sector al mismo
     * tiempo. Una gana; la otra descubre que la fila cambió desde que la leyó. No es
     * una falla del servidor sino un conflicto, y se resuelve reintentando: 409.
     */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ProblemDetail> handleOptimisticLock(OptimisticLockingFailureException ex) {
        log.warn("Concurrent update conflict: {}", ex.getMessage());
        return build(HttpStatus.CONFLICT, "CONCURRENT_UPDATE",
                "The resource was modified by another request, please try again");
    }

    /** Una constraint de la base (ej. UNIQUE) rechazó la escritura. El detalle de la DB no se expone. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Data integrity violation: {}", ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, "DATA_INTEGRITY_VIOLATION", "The request conflicts with existing data");
    }

    // ---- MercadoPago ----
    // Ojo: un pago RECHAZADO no es una excepción (MP responde 201 con status "rejected").
    // Esto cubre errores de la API: token de tarjeta inválido, credenciales mal configuradas, MP caído.

    @ExceptionHandler(MPApiException.class)
    public ResponseEntity<ProblemDetail> handleMercadoPagoApi(MPApiException ex) {
        int providerStatus = ex.getStatusCode();
        log.error("MercadoPago API error: status={} body={}", providerStatus,
                ex.getApiResponse() != null ? ex.getApiResponse().getContent() : "<none>");

        // 400 de MP = los datos de pago que mandó el cliente son inválidos.
        // Cualquier otro (401 por access-token, 5xx...) es problema nuestro o de MP, no del cliente.
        if (providerStatus == HttpStatus.BAD_REQUEST.value()) {
            return build(HttpStatus.BAD_REQUEST, "INVALID_PAYMENT_DATA", "The payment data was rejected by the payment provider");
        }
        return build(HttpStatus.BAD_GATEWAY, "PAYMENT_PROVIDER_ERROR", "The payment provider returned an unexpected error");
    }

    @ExceptionHandler(MPException.class)
    public ResponseEntity<ProblemDetail> handleMercadoPagoConnection(MPException ex) {
        log.error("Could not reach MercadoPago", ex);
        return build(HttpStatus.SERVICE_UNAVAILABLE, "PAYMENT_PROVIDER_UNAVAILABLE", "The payment provider is unavailable, try again later");
    }

    // ---- Llamadas a otros microservicios (ms-catalog vía RestTemplate) ----
    // Un 404 de catálogo ya se traduce a ResourceNotFoundException en el servicio;
    // lo que llega acá es un error inesperado del servicio remoto o que no responde.

    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<ProblemDetail> handleUpstreamError(RestClientResponseException ex) {
        log.error("Upstream service error: status={} body={}", ex.getStatusCode(), ex.getResponseBodyAsString());
        return build(HttpStatus.BAD_GATEWAY, "UPSTREAM_ERROR", "A dependent service returned an error");
    }

    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<ProblemDetail> handleUpstreamUnavailable(ResourceAccessException ex) {
        log.error("Upstream service unreachable", ex);
        return build(HttpStatus.SERVICE_UNAVAILABLE, "UPSTREAM_UNAVAILABLE", "A dependent service is unavailable, try again later");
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
