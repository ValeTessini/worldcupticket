package com.worldcupticket.gateway.security;

import com.worldcupticket.gateway.exception.UnauthorizedException;
import com.worldcupticket.gateway.service.JWTService;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.function.HandlerFilterFunction;
import org.springframework.web.servlet.function.HandlerFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

import lombok.AllArgsConstructor;

@Component
@AllArgsConstructor
public class JwtValidationFilter implements HandlerFilterFunction<ServerResponse, ServerResponse>{

    public static final String AUTH_HEADER = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";
    public final JWTService jwtService;

    @Override
    public ServerResponse filter(ServerRequest request,HandlerFunction<ServerResponse> next) throws Exception {

        if (isPublic(request)) {
            return next.handle(request);
        }

        String token = request.headers().firstHeader(AUTH_HEADER);
        // Se lanza una excepción en vez de armar la respuesta acá: así el 401 lo
        // construye GlobalExceptionHandler con el mismo formato que el resto.
        if(token == null || !token.startsWith(BEARER_PREFIX)){
            throw new UnauthorizedException("Authentication is required to access this resource");
        }

        String jwtToken = token.substring(7);
        if(!jwtService.validateToken(jwtToken)){
            throw new UnauthorizedException("Invalid or expired token");
        }

        return next.handle(request);

    }

    /**
     * Una ruta es pública solo si coincide método Y path con esta lista.
     * Todo lo que no esté acá exige un JWT válido (deny by default).
     *
     * Mantener sincronizada con el SecurityConfig de cada servicio: si una ruta es
     * pública allá pero no figura acá, el gateway la bloquea con 401.
     */
    private static final Map<HttpMethod, List<String>> PUBLIC_ROUTES = Map.of(
        HttpMethod.OPTIONS, List.of("/**"),                              // preflight de CORS
        HttpMethod.POST, List.of(
            "/api/auth/**",                                              // login y registro
            "/api/sales/payments/webhooks/**"),                          // MercadoPago no manda JWT
        HttpMethod.GET, List.of(
            "/api/catalog/**",                                           // catálogo público
            "/api/sales/matches/*/stock"));                              // disponibilidad pública

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    private boolean isPublic(ServerRequest request) {
        return PUBLIC_ROUTES.getOrDefault(request.method(), List.of()).stream()
            .anyMatch(pattern -> PATH_MATCHER.match(pattern, request.path()));
    }

}
