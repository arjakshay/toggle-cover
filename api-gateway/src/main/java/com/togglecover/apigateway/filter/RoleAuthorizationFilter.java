package com.togglecover.apigateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.List;

@Component
@Slf4j
public class RoleAuthorizationFilter extends AbstractGatewayFilterFactory<RoleAuthorizationFilter.Config> {

    public RoleAuthorizationFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();
            String path = request.getURI().getPath();

            // Check if this path requires specific roles
            String requiredRoles = getRequiredRolesForPath(path, config);
            if (requiredRoles == null || requiredRoles.isEmpty()) {
                return chain.filter(exchange);
            }

            // Get user role from headers (added by AuthenticationFilter)
            String userRole = request.getHeaders().getFirst("X-User-Role");
            if (userRole == null) {
                return onError(exchange, "User role not found", HttpStatus.FORBIDDEN);
            }

            // Check if user has required role
            List<String> requiredRolesList = Arrays.asList(requiredRoles.split(","));
            if (!requiredRolesList.contains(userRole)) {
                return onError(exchange, "Insufficient permissions", HttpStatus.FORBIDDEN);
            }

            return chain.filter(exchange);
        };
    }

    private String getRequiredRolesForPath(String path, Config config) {
        // Analytics endpoints require ADMIN or PARTNER_ADMIN
        if (path.startsWith("/api/v1/analytics/")) {
            return "ADMIN,PARTNER_ADMIN";
        }

        // Partner endpoints require PARTNER_ADMIN or ADMIN
        if (path.startsWith("/api/v1/partners/") &&
                !path.contains("/register") &&
                !path.contains("/login")) {
            return "PARTNER_ADMIN,ADMIN";
        }

        // Insurance admin endpoints require ADMIN
        if (path.startsWith("/api/v1/insurance/admin/")) {
            return "ADMIN";
        }

        return null;
    }

    private Mono<Void> onError(ServerWebExchange exchange, String err, HttpStatus httpStatus) {
        exchange.getResponse().setStatusCode(httpStatus);
        return exchange.getResponse().setComplete();
    }

    public static class Config {
        // Configuration properties if needed
    }
}