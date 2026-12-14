package edu.sunbaby.sms.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Strips any client-supplied internal identity headers (X-Auth-*) so downstream
 * microservices only trust headers injected by the Gateway after JWT validation.
 */
@Component
public class SecurityHeaderSanitizerFilter implements GlobalFilter, Ordered {

    private static final List<String> PROTECTED_IDENTITY_HEADERS = List.of(
            "X-Auth-User-Id",
            "X-Auth-Roles",
            "X-Auth-Student-Ids"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest sanitized = exchange.getRequest()
                .mutate()
                .headers(headers -> PROTECTED_IDENTITY_HEADERS.forEach(headers::remove))
                .build();
        return chain.filter(exchange.mutate().request(sanitized).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 1;
    }
}
