package edu.sunbaby.sms.gateway.security;

import edu.sunbaby.sms.gateway.filter.CorrelationIdGlobalFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

/**
 * Stateless WebFlux security foundation for the API Gateway:
 * - Blocks /internal/** from external ingress (403 Forbidden)
 * - Ensures X-Correlation-Id is present even on short-circuited security responses
 * - Permits public auth/JWKS/health endpoints and requires Bearer auth on protected routes
 */
@Configuration
@EnableWebFluxSecurity
public class GatewaySecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers("/internal/**").denyAll()
                        .pathMatchers(
                                "/actuator/health",
                                "/actuator/health/**",
                                "/actuator/info",
                                "/.well-known/jwks.json",
                                "/api/v1/auth/login",
                                "/api/v1/auth/refresh"
                        ).permitAll()
                        .anyExchange().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((exchange, ex) ->
                                writeJsonError(exchange, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                                        "Missing or invalid Bearer authentication token."))
                        .accessDeniedHandler((exchange, ex) ->
                                writeJsonError(exchange, HttpStatus.FORBIDDEN, "FORBIDDEN",
                                        "Access to this resource is forbidden."))
                )
                .build();
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public WebFilter correlationAndInternalBlockFilter() {
        return (exchange, chain) -> {
            String incoming = exchange.getRequest().getHeaders().getFirst(CorrelationIdGlobalFilter.CORRELATION_ID_HEADER);
            String correlationId = StringUtils.hasText(incoming) ? incoming.trim() : UUID.randomUUID().toString();
            exchange.getResponse().getHeaders().set(CorrelationIdGlobalFilter.CORRELATION_ID_HEADER, correlationId);
            String path = exchange.getRequest().getURI().getPath();
            if (path.startsWith("/internal/") || path.equals("/internal")) {
                return writeJsonError(exchange, HttpStatus.FORBIDDEN, "INTERNAL_ROUTE_BLOCKED",
                        "Internal service endpoints are not accessible through the API Gateway.");
            }
            return chain.filter(exchange);
        };
    }

    private Mono<Void> writeJsonError(ServerWebExchange exchange, HttpStatus status, String errorCode, String message) {
        String correlationId = exchange.getResponse().getHeaders()
                .getFirst(CorrelationIdGlobalFilter.CORRELATION_ID_HEADER);
        String body = """
                {"success":false,"timestamp":"%s","correlationId":"%s","path":"%s","status":%d,"errorCode":"%s","message":"%s"}
                """.formatted(
                Instant.now().toString(),
                correlationId != null ? correlationId : "",
                exchange.getRequest().getURI().getPath(),
                status.value(),
                errorCode,
                message
        ).trim();

        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        DataBuffer buffer = exchange.getResponse().bufferFactory()
                .wrap(body.getBytes(StandardCharsets.UTF_8));
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }
}
