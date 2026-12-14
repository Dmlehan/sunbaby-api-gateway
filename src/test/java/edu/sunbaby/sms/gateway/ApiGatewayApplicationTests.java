package edu.sunbaby.sms.gateway;

import edu.sunbaby.sms.gateway.filter.CorrelationIdGlobalFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests verifying API Gateway health, Eureka-backed routes,
 * correlation ID propagation, and security foundation rules.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.cloud.config.enabled=false",
                "eureka.client.enabled=false"
        }
)
class ApiGatewayApplicationTests {

    @LocalServerPort
    private int port;

    @Autowired
    private RouteLocator routeLocator;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void actuatorHealthAndReadinessShouldBeUpWithCorrelationId() throws IOException, InterruptedException {
        HttpResponse<String> health = get("/actuator/health", null);
        assertThat(health.statusCode()).isEqualTo(200);
        assertThat(health.body()).contains("\"status\":\"UP\"");
        assertThat(health.headers().firstValue(CorrelationIdGlobalFilter.CORRELATION_ID_HEADER)).isPresent();

        HttpResponse<String> readiness = get("/actuator/health/readiness", "test-corr-123");
        assertThat(readiness.statusCode()).isEqualTo(200);
        assertThat(readiness.body()).contains("\"status\":\"UP\"");
        assertThat(readiness.headers().firstValue(CorrelationIdGlobalFilter.CORRELATION_ID_HEADER))
                .contains("test-corr-123");
    }

    @Test
    void internalRoutesShouldBeBlockedWith403Forbidden() throws IOException, InterruptedException {
        HttpResponse<String> response = get("/internal/v1/students/123", "corr-internal-1");
        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(response.body()).contains("INTERNAL_ROUTE_BLOCKED");
        assertThat(response.headers().firstValue(CorrelationIdGlobalFilter.CORRELATION_ID_HEADER))
                .contains("corr-internal-1");
    }

    @Test
    void protectedRoutesWithoutBearerTokenShouldReturn401Unauthorized() throws IOException, InterruptedException {
        HttpResponse<String> response = get("/api/v1/students", null);
        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.body()).contains("UNAUTHORIZED");
    }

    @Test
    void shouldRegisterDiscoveryRoutesForStudentPaymentAndExamServices() {
        List<String> routeIds = routeLocator.getRoutes()
                .map(Route::getId)
                .collectList()
                .block();

        assertThat(routeIds).contains(
                "student-service-auth-jwks",
                "student-service-domain",
                "payment-service-domain",
                "exam-service-domain"
        );
    }

    private HttpResponse<String> get(String path, String correlationId) throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .GET();
        if (correlationId != null) {
            builder.header(CorrelationIdGlobalFilter.CORRELATION_ID_HEADER, correlationId);
        }
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
