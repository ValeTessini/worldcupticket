package com.worldcupticket.gateway.exception;

import java.io.UncheckedIOException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Manejo de errores PROPIOS del gateway, con el mismo formato RFC 9457 que los
 * microservicios.
 *
 * Importante: si un microservicio responde 404/409/etc., eso NO es una excepción
 * para el gateway; la respuesta (con su Problem Details) se reenvía tal cual al
 * cliente. Acá solo llegan los casos en que el gateway no pudo obtener respuesta:
 *
 * <ul>
 *   <li>401: falta el token o es inválido (JwtValidationFilter)</li>
 *   <li>503: el servicio destino no tiene instancias registradas en Eureka</li>
 *   <li>502: el servicio destino no acepta conexiones / cortó la conexión</li>
 *   <li>504: el servicio destino no respondió a tiempo</li>
 * </ul>
 *
 * Los @RestControllerAdvice globales también aplican a las rutas funcionales
 * (RouterFunction/HandlerFunction) que usa Spring Cloud Gateway MVC.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ProblemDetail> handleUnauthorized(UnauthorizedException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(problem(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", ex.getMessage()));
    }

    /** El load balancer tira 503 cuando no encuentra instancias del servicio en Eureka. */
    @ExceptionHandler(HttpServerErrorException.class)
    public ResponseEntity<ProblemDetail> handleLoadBalancer(HttpServerErrorException ex) {
        log.error("Gateway routing error: {}", ex.getMessage());
        if (ex.getStatusCode().value() == HttpStatus.SERVICE_UNAVAILABLE.value()) {
            return build(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE",
                    "The requested service is temporarily unavailable");
        }
        return build(HttpStatus.BAD_GATEWAY, "BAD_GATEWAY", "The requested service returned an invalid response");
    }

    /** Errores de red al reenviar el request al microservicio. */
    @ExceptionHandler({ ResourceAccessException.class, UncheckedIOException.class })
    public ResponseEntity<ProblemDetail> handleUpstreamIo(RuntimeException ex) {
        if (isTimeout(ex)) {
            log.error("Upstream timeout: {}", ex.getMessage());
            return build(HttpStatus.GATEWAY_TIMEOUT, "GATEWAY_TIMEOUT", "The requested service did not respond in time");
        }
        log.error("Upstream unreachable: {}", ex.getMessage());
        return build(HttpStatus.BAD_GATEWAY, "BAD_GATEWAY", "The requested service could not be reached");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred");
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        // Si el handler ya le puso un code específico, se respeta.
        if (body instanceof ProblemDetail problem && !hasCode(problem)) {
            addCommonProperties(problem, codeFor(statusCode));
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    private static boolean hasCode(ProblemDetail problem) {
        return problem.getProperties() != null && problem.getProperties().containsKey("code");
    }

    private static boolean isTimeout(Throwable ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException) {
                return true;
            }
        }
        return false;
    }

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

    private static String codeFor(HttpStatusCode statusCode) {
        HttpStatus status = HttpStatus.resolve(statusCode.value());
        return status != null ? status.name() : "HTTP_" + statusCode.value();
    }
}
