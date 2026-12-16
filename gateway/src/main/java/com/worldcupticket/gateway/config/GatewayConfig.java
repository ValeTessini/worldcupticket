package com.worldcupticket.gateway.config;

import static org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions.lb;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RequestPredicates;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.RouterFunctions;
import org.springframework.web.servlet.function.ServerResponse;

import com.worldcupticket.gateway.security.JwtValidationFilter;

import lombok.AllArgsConstructor;

@Configuration
@AllArgsConstructor
public class GatewayConfig {

    private final JwtValidationFilter jwtValidationFilter;

    @Bean
    public RouterFunction<ServerResponse> routeFunctionWithFilter() {
        return RouterFunctions.route()
            .route(RequestPredicates.path("/api/auth/**"), http())
            .route(RequestPredicates.path("/api/users/**"), http())
            // Los filtros corren en el orden en que se agregan: primero se valida
            // el token y recién después se busca una instancia en Eureka.
            .filter(jwtValidationFilter)
            .filter(lb("ms-users"))
            .build();
    }

    @Bean
    public RouterFunction<ServerResponse>  catalogRoute() {
        return RouterFunctions.route()
            .route(RequestPredicates.path("/api/catalog/**"), http())
            .filter(lb("ms-catalog"))
            .build();
    }

    @Bean
    public RouterFunction<ServerResponse>  salesRoute() {
        return RouterFunctions.route()
            .route(RequestPredicates.path("/api/sales/**"), http())
            .filter(lb("ms-sales"))
            .build();
    }

}
