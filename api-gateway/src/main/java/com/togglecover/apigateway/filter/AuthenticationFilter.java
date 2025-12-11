package com.togglecover.apigateway.filter;

import com.togglecover.common.dto.JwtToken;
import com.togglecover.common.exception.JwtTokenMalformedException;
import com.togglecover.common.exception.JwtTokenMissingException;
import com.togglecover.common.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
@Slf4j
public class AuthenticationFilter extends AbstractGatewayFilterFactory<AuthenticationFilter.Config> {

    @Autowired
    private JwtUtil jwtUtil;

    public AuthenticationFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();

            // Check if path is excluded from authentication
            String path = request.getURI().getPath();
            if (isExcludedPath(path)) {
                return chain.filter(exchange);
            }

            if (!request.getHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
                return onError(exchange, "Missing authorization header", HttpStatus.UNAUTHORIZED);
            }

            String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return onError(exchange, "Invalid authorization header format", HttpStatus.UNAUTHORIZED);
            }

            String token = authHeader.substring(7);

            try {
                JwtToken jwtToken = jwtUtil.validateToken(token);

                // Add user info to request headers
                request = exchange.getRequest().mutate()
                        .header("X-User-Id", jwtToken.getUserId())
                        .header("X-User-Role", jwtToken.getRole())
                        .header("X-User-Phone", jwtToken.getPhone())
                        .build();

            } catch (JwtTokenMalformedException | JwtTokenMissingException e) {
                log.error("Invalid token: {}", e.getMessage());
                return onError(exchange, "Invalid or expired token", HttpStatus.UNAUTHORIZED);
            }

            return chain.filter(exchange.mutate().request(request).build());
        };
    }

    private boolean isExcludedPath(String path) {
        return path.startsWith("/api/v1/auth/") ||
                path.startsWith("/api/v1/partners/register") ||
                path.startsWith("/api/v1/partners/login") ||
                path.startsWith("/actuator/") ||
                path.startsWith("/eureka/") ||
                path.startsWith("/v3/api-docs/") ||
                path.startsWith("/swagger-ui/") ||
                path.equals("/swagger-ui.html") ||
                path.startsWith("/webjars/");
    }

    private Mono<Void> onError(ServerWebExchange exchange, String err, HttpStatus httpStatus) {
        exchange.getResponse().setStatusCode(httpStatus);
        return exchange.getResponse().setComplete();
    }

    public static class Config {
        // Configuration properties if needed
    }
}