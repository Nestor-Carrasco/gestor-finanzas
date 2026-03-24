# Sistema de Gestion de Finanzas Personales

Sistema de microservicios para gestión de finanzas personales. Registro de transacciones, presupuestos mensuales con alertas automáticas y notificaciones en tiempo real.

## Arquitectura

```
                         ┌──────────────┐
                         │  API Gateway │  ← punto de entrada único
                         └──────┬───────┘
                ┌───────────┬───┴────┬───────────────┐
                ▼           ▼        ▼               ▼
         user-service  transaction  budget    notification
         (auth + JWT)   -service   -service     -service
                │                     │
                │ OAuth2 M2M          │ Feign
                └─────────────────────┘
                         │
              ┌──────────┼──────────┐
              ▼          ▼          ▼
          PostgreSQL   Redis    RabbitMQ
```

- **user-service** — registro, login, JWT RS256, refresh token rotation, OAuth2 Authorization Server
- **transaction-service** — CRUD de ingresos/gastos, audit trail, soft-delete, idempotency keys
- **budget-service** — presupuestos mensuales, alertas al 80%/100%, reconciliación automática
- **notification-service** — notificaciones por eventos asíncronos (presupuesto excedido, transacciones grandes)
- **API Gateway** — enrutamiento, rate limiting por IP, CORS
- **gestorfinanzas-security-starter** — librería compartida de seguridad (defensa en profundidad)

## Requisitos

- Java 21

No es necesario instalar Maven. El proyecto incluye Maven Wrapper (`mvnw`) que descarga la versión correcta automáticamente.

```bash
git clone <url-del-repo>
cd gestor-finanzas
./mvnw clean install
```

En Windows:
```bash
mvnw.cmd clean install
```

## Stack Tecnológico

| Capa | Tecnologías |
|------|-------------|
| Lenguaje | Java 21 (records, sealed interfaces, pattern matching, virtual threads) |
| Framework | Spring Boot 3.x, Spring Cloud 2023.0.x |
| Seguridad | Spring Security, JWT RS256 (jjwt), Spring Authorization Server |
| Datos | Spring Data JPA, PostgreSQL 16, Flyway, Hibernate Envers |
| Mensajería | RabbitMQ (eventos asíncronos, DLQ) |
| Cache/Sesión | Redis (token revocation, refresh tokens, rate limiting) |
| Discovery | Eureka Server |
| Config | Spring Cloud Config Server |
| Gateway | Spring Cloud Gateway (WebFlux) |
| Resiliencia | Resilience4j (circuit breaker), Bucket4j (rate limiting) |
| Observabilidad | Micrometer Tracing, Zipkin, Logback JSON, Correlation ID |
| Testing | JUnit 5, Mockito, Testcontainers, WireMock, Spring Cloud Contract |
| Contenedores | Docker Compose, Dockerfiles multi-stage |

## Metodologías y Procedimientos

### TDD estricto (Red-Green-Refactor)

Cada componente se desarrolla en tres pasos:

1. **Red** — escribir el test que falla
2. **Green** — escribir el código mínimo para que pase
3. **Refactor** — limpiar sin romper tests

Niveles de testing: unitarios (Mockito), integración (Testcontainers), contrato (Spring Cloud Contract), E2E.

### Seguridad — Defensa en Profundidad

Múltiples capas de protección independientes, si una falla las demás siguen protegiendo:

- **Autenticación JWT RS256** — claves asimétricas RSA 4096-bit, solo user-service firma tokens
- **Token revocation** — blacklist en Redis con TTL, fail-closed si Redis cae
- **Refresh token rotation** — rotación en cada uso con detección de reuso (RFC 6819)
- **Brute force protection** — bloqueo de cuenta tras 5 intentos + rate limit por IP en Gateway
- **Tenant isolation (BOLA)** — cada servicio valida que el usuario solo acceda a sus datos
- **Password history** — rechaza los últimos 5 passwords usados
- **Anti-enumeración** — respuestas idénticas para emails existentes e inexistentes

### OAuth2 Client Credentials (M2M)

Comunicación entre servicios sin intervención humana (RFC 6749 §4.4):

```
budget-service ──POST /oauth2/token──▶ user-service (Authorization Server)
                                              │
                                        JWT de servicio (5 min TTL)
                                              │
budget-service ──GET /transactions/summary──▶ transaction-service
               (Bearer <service-jwt>)
```

- user-service actúa como Authorization Server OAuth2
- budget-service se autentica con client_id/client_secret
- transaction-service valida el JWT con la misma clave pública RSA
- `SmartFeignAuthInterceptor` decide automáticamente: JWT de usuario o token M2M

### Consistencia Eventual (Event-Driven)

```
transaction-service ──TransactionCreatedEvent──▶ RabbitMQ ──▶ budget-service
                                                          ──▶ notification-service
```

- Eventos con idempotency (tabla `processed_events` en misma transacción)
- Reconciliación horaria vía job @Scheduled corrige drift
- Dead Letter Queue con retry y TTL
