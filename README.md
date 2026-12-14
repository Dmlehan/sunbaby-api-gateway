# Sun Baby API Gateway (`sunbaby-api-gateway`)

**Spring Cloud API Gateway** for the **Sun Baby English Student Management System** (ITS 2130 – Enterprise Cloud Architecture).

## Role in Architecture
- **Parent Repository:** `sunbaby-backend-platform` (Git submodule)
- **Port:** `8080`
- **Stack:** Java 25, Spring Boot `4.0.10`, Spring Cloud `2025.1.5` (`spring-cloud-starter-gateway-server-webflux`, `spring-cloud-starter-netflix-eureka-client`, `spring-cloud-starter-config`, `spring-boot-starter-security`, `spring-boot-starter-actuator`)

## Implemented Capabilities (Phase 1)
- **Service Discovery Routing:** Routes `/api/v1/**` to `lb://sunbaby-student-service`, `lb://sunbaby-payment-service`, and `lb://sunbaby-exam-service` via Eureka.
- **Correlation ID Propagation:** `CorrelationIdGlobalFilter` ensures `X-Correlation-Id` is generated or propagated on all requests and responses.
- **Security Foundations:** Stateless WebFlux security (`GatewaySecurityConfig`), `/internal/**` external ingress blocking (`403`), `X-Auth-*` header spoofing protection (`SecurityHeaderSanitizerFilter`), and `401` enforcement on unauthenticated `/api/v1/**` calls.

## Build, Test & Run (Java 25, Non-Containerized)

```powershell
$env:JAVA_HOME = "C:\Users\USER\.jdks\jdk-25.0.5.1+2"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

# Build & run automated tests
mvn clean test package

# Run API Gateway (start Config Server and Eureka Server first)
java -jar target/sunbaby-api-gateway-0.1.0-SNAPSHOT.jar
```

## Health & Verification Endpoints
- `GET http://localhost:8080/actuator/health`
- `GET http://localhost:8080/actuator/health/readiness`
- `GET http://localhost:8080/actuator/gateway/routes`
