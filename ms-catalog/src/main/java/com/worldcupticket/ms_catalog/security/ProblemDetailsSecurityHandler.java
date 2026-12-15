package com.worldcupticket.ms_catalog.security;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Los errores de Spring Security ocurren en los filtros, ANTES de llegar a un
 * controller, así que un @RestControllerAdvice no los ve.
 *
 * Esta clase los reenvía al HandlerExceptionResolver de Spring MVC, que a su vez
 * invoca a GlobalExceptionHandler. Resultado: 401/403 con el mismo formato
 * Problem Details que el resto de los errores, definido en un solo lugar.
 *
 * Además corrige el default de Spring Security sin formLogin/httpBasic
 * (Http403ForbiddenEntryPoint), que responde 403 a requests sin token cuando lo
 * correcto es 401.
 */
@Component
public class ProblemDetailsSecurityHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final HandlerExceptionResolver resolver;

    public ProblemDetailsSecurityHandler(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex) {
        resolver.resolveException(request, response, null, ex);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex) {
        resolver.resolveException(request, response, null, ex);
    }
}
