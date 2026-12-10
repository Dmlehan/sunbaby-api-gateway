# Sun Baby API Gateway (`sunbaby-api-gateway`)

**Spring Cloud API Gateway** for the **Sun Baby English Student Management System** (ITS 2130 – Enterprise Cloud Architecture).

## Role in Architecture
- **Parent Repository:** `sunbaby-backend-platform` (Git submodule)
- **Port:** `8080`
- **Stack:** Java 25, Spring Boot, Spring Cloud Gateway, Eureka Client
- **Responsibilities:** Unified ingress routing (`/api/v1/**`), stateless JWT authentication/validation, RBAC identity header propagation, CORS, and rate limiting.

## Status
Repository structure initialized. Application implementation pending design approval.
