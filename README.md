# Sparks — Mantenimiento y Seguridad de Planta

**Sparks** es una API REST en Spring Boot para gestionar el mantenimiento y la seguridad de una planta petroquímica **ficticia** (Planta Ingeniero White, Polo de Bahía Blanca): equipos, órdenes de trabajo, permisos de trabajo con doble firma e inspecciones con alertas de vencimiento. Proyecto de portfolio.

La especificación completa está en [`docs/SPEC.md`](docs/SPEC.md).

**Estado:** Etapa 0 (base del proyecto).

## Requisitos
- Java 21 o superior
- Docker con Compose (Docker Desktop u OrbStack). Lo usan la base local y los tests con Testcontainers.

## Cómo correrlo
```bash
cp .env.example .env
docker compose up -d                                       # PostgreSQL 16
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev      # API en http://localhost:8080
```

- Salud: http://localhost:8080/actuator/health
- Swagger UI: http://localhost:8080/swagger-ui.html

## Tests
```bash
./mvnw verify
```
Corre los tests unitarios y de slice (`*Test`) y los de integración contra PostgreSQL real en Testcontainers (`*IT`). El reporte de cobertura queda en `target/site/jacoco/index.html`.

## Stack
Java 21 · Spring Boot 3.5 · PostgreSQL 16 · Flyway · MapStruct · springdoc-openapi · JUnit 5 + Testcontainers · JaCoCo · GitHub Actions
