package com.worldcupticket.gateway.security;

import com.worldcupticket.gateway.exception.UnauthorizedException;
import com.worldcupticket.gateway.service.JWTService;

import org.springframework.stereotype.Component;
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

        String path = request.path();
        if (path.startsWith("/api/auth/")) {
            // La IP del cliente se resuelve en el borde para que ms-users no confie
            // en un X-Forwarded-For enviado por el cliente (evita spoofing del limite).
            String clientIp = request.remoteAddress()
                    .map(address -> address.getAddress().getHostAddress())
                    .orElse("unknown");
            ServerRequest sanitized = ServerRequest.from(request)
                    .headers(headers -> headers.set("X-Forwarded-For", clientIp))
                    .build();
            return next.handle(sanitized);
        }
        if (path.startsWith("/api/catalog/")) {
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

}
