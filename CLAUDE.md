# CLAUDE.md — Sparks

Sparks — proyecto de portfolio: API REST de mantenimiento y seguridad de planta
(Spring Boot 3, Java 21, PostgreSQL, JWT). La especificación completa está en
`docs/SPEC.md`: leela antes de cualquier tarea y respetala.

## Reglas
- Trabajar una etapa de la sección 9 por vez; no adelantar funcionalidades.
- Mostrar el plan de archivos antes de escribir código.
- Esquema solo por migraciones Flyway nuevas; nunca editar una ya aplicada.
- Reglas de negocio y transiciones en el dominio, nunca en controllers.
- Cada regla (R1–R8) y transición con su test; Testcontainers, nada de H2.
- Usar el bean `Clock`; nunca `now()` directo.
- Terminar cada tarea con `./mvnw verify` en verde.

## Comandos
- `docker compose up -d` — levanta PostgreSQL
- `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev` — corre la API
- `./mvnw verify` — tests + cobertura
