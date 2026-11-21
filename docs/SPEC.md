# Especificación: Sparks — Sistema de Mantenimiento y Seguridad de Planta

> **Sparks** es el nombre del software. La planta que gestiona ("Planta Ingeniero White") es ficticia.

## 1. Contexto y alcance

API REST en Spring Boot para gestionar el mantenimiento y la seguridad de una planta petroquímica ficticia del Polo de Bahía Blanca ("Planta Ingeniero White"). Es un proyecto de portfolio para búsquedas de Backend Java: lo que tiene que lucir son las reglas de negocio entre entidades, los tests y la prolijidad, no la cantidad de pantallas.

**Objetivo del MVP:** que un supervisor, un técnico de mantenimiento, un operador y alguien de HSE puedan, cada uno con su rol, gestionar equipos, órdenes de trabajo, permisos de trabajo e inspecciones con alertas de vencimiento.

**Dentro del alcance**
- Registro de equipos y activos con ubicación jerárquica e historial.
- Órdenes de trabajo (OT) correctivas y preventivas, con estados y asignación.
- Planes preventivos que generan OTs automáticamente.
- Permisos de trabajo con flujo de aprobación (supervisor y, según el tipo, HSE).
- Inspecciones periódicas con alertas de vencimiento.
- Autenticación JWT y autorización por rol.
- Frontend simple para demostrar los flujos.

**Fuera del alcance del MVP**
- Inventario de repuestos y compras.
- Costos y presupuestos de mantenimiento.
- Adjuntos (fotos, PDFs), notificaciones push y app mobile.
- Multi-planta y multi-tenant.
- Integración con sistemas reales (SAP PM, DCS, etc.).

**Regla de nombres:** la planta, la empresa y los equipos son ficticios. No usar nombres de empresas reales del Polo.

## 2. Stack y convenciones

Java 21 y Spring Boot 3, con PostgreSQL 16 y migraciones Flyway. Todo se levanta con `docker compose up`.

| Capa | Elección | Nota |
|---|---|---|
| Lenguaje | Java 21 | Records para DTOs, `switch` con pattern matching donde aporte |
| Framework | Spring Boot 3.x | Web, Data JPA, Validation, Security, Actuator |
| Build | Maven | Wrapper incluido (`./mvnw`) |
| Base de datos | PostgreSQL 16 | Esquema solo por Flyway; `spring.jpa.hibernate.ddl-auto=validate` |
| Mapeo | MapStruct | Entidad ↔ DTO; nunca exponer entidades en la API |
| Seguridad | Spring Security + JWT | Stateless, BCrypt, `@PreAuthorize` por rol |
| Docs API | springdoc-openapi | Swagger UI en `/swagger-ui.html` |
| Tests | JUnit 5, Mockito, AssertJ, Testcontainers | Nada de H2 |
| Cobertura | JaCoCo | Reporte en CI |
| CI | GitHub Actions | `./mvnw verify` en cada push |
| Frontend | React + Vite + TypeScript | Carpeta `/frontend`, simple |

**Estructura de paquetes (por feature, no por capa)**

```
com.aerialt.sparks
├── common/        (errores, auditoría, utilidades, config)
├── security/      (JWT, filtros, usuarios, auth controller)
├── ubicaciones/
├── equipos/       (equipo, equipo_evento)
├── ordenes/       (orden_trabajo, plan_preventivo)
├── permisos/      (permiso_trabajo, aprobacion_permiso)
├── inspecciones/  (tipo_inspeccion, inspeccion)
└── alertas/
```

Cada feature tiene `Controller`, `Service`, `Repository`, entidades, DTOs (`*Request`, `*Response`) y `Mapper`.

**Convenciones para Claude Code**
- Código, nombres de clases y endpoints en español del dominio (`OrdenTrabajo`, `/api/ordenes`); comentarios en español.
- Las reglas de negocio viven en las entidades o en los services, nunca en los controllers.
- Las transiciones de estado son métodos del dominio (`ot.iniciar(usuario)`), no setters de `estado`.
- Errores de dominio = excepciones propias (`TransicionInvalidaException`, `ReglaNegocioException`, `RecursoNoEncontradoException`) traducidas a `ProblemDetail` (RFC 9457) en un `@RestControllerAdvice`.
- Listados paginados con `Pageable`; filtros con Specifications.
- Entidades con `@Version` para lock optimista y `created_at` / `updated_at` auditados.
- Fechas en `Instant` (UTC) o `LocalDate` para vencimientos; zona de negocio `America/Argentina/Buenos_Aires`.
- Hora del sistema inyectada con un bean `Clock` para poder testear jobs y vencimientos.
- Cada cambio de esquema = una nueva migración `V<n>__descripcion.sql`; nunca editar una migración ya aplicada.
- No avanzar de etapa sin que `./mvnw verify` pase.

## 3. Glosario del dominio

| Término | Significado en este sistema |
|---|---|
| Activo / equipo | Bien físico mantenible: bomba, compresor, intercambiador, recipiente, válvula de seguridad |
| Tag | Identificador único de un equipo en planta, ej. `P-101A` (bomba), `K-201` (compresor), `E-305` (intercambiador), `PSV-410` (válvula de seguridad) |
| Criticidad | A (parada de planta o riesgo de seguridad), B (afecta producción), C (sin impacto inmediato) |
| OT | Orden de trabajo: una tarea de mantenimiento sobre un equipo |
| Correctivo | Mantenimiento que repara una falla detectada |
| Preventivo | Mantenimiento programado por frecuencia para evitar fallas |
| Permiso de trabajo (PT) | Autorización formal para ejecutar un trabajo con riesgos, con validez limitada en el tiempo |
| Trabajo en caliente | Trabajo con llama, chispa o calor (soldadura, amolado) |
| Espacio confinado | Recinto de acceso restringido y ventilación deficiente (tanque, recipiente) |
| LOTO | Lockout / Tagout: bloqueo y etiquetado de fuentes de energía antes de intervenir |
| Medición de gases | Control de O2, explosividad (LEL), H2S y CO antes de trabajos de riesgo |
| HSE | Health, Safety & Environment: área de seguridad, salud y ambiente |
| Inspección | Verificación periódica de un equipo con resultado apto / no apto, con fecha de vencimiento |

## 4. Roles y permisos

Cinco roles, uno por usuario: `OPERADOR`, `SUPERVISOR`, `MANTENIMIENTO`, `HSE` y `ADMIN` (solo gestión de usuarios y datos maestros). La autorización se aplica con `@PreAuthorize` en los services y se testea por rol.

| Acción | Operador | Supervisor | Mantenimiento | HSE | Admin |
|---|---|---|---|---|---|
| Ver equipos, ubicaciones e historial | Sí | Sí | Sí | Sí | Sí |
| Crear / editar equipos y ubicaciones | No | Sí | No | No | Sí |
| Pedir OT correctiva | Sí | Sí | Sí | Sí | No |
| Asignar, cancelar y cerrar OT | No | Sí | No | No | No |
| Iniciar, pausar y completar OT asignada | No | No | Sí (solo las suyas) | No | No |
| Crear planes preventivos | No | Sí | No | No | No |
| Solicitar permiso de trabajo | No | No | Sí | No | No |
| Aprobar permiso (1.ª firma) | No | Sí | No | No | No |
| Aprobar permiso de alto riesgo (2.ª firma) | No | No | No | Sí | No |
| Suspender un permiso activo | No | Sí | No | Sí | No |
| Registrar inspección | No | No | Sí | Sí | No |
| Configurar tipos de inspección | No | No | No | Sí | No |
| Ver alertas | Las de su rol | Las de su rol | Las de su rol | Las de su rol | No |
| Gestionar usuarios | No | No | No | No | Sí |

Regla adicional: nadie puede aprobar un permiso que él mismo solicitó.

## 5. Modelo de datos

Doce tablas en cinco grupos: usuarios, activos, mantenimiento, permisos e inspecciones/alertas. Los enums se guardan como `VARCHAR` con `CHECK` y se mapean con `@Enumerated(EnumType.STRING)`. Cada tabla se crea en la migración de la etapa que la necesita (sección 9), no todas juntas.

**Relaciones principales**
- `ubicacion` 1—N `ubicacion` (jerarquía PLANTA → AREA → UNIDAD)
- `ubicacion` 1—N `equipo`
- `equipo` 1—N `equipo_evento`, `orden_trabajo`, `plan_preventivo`, `inspeccion`
- `plan_preventivo` 1—N `orden_trabajo` (las preventivas generadas)
- `orden_trabajo` 1—N `permiso_trabajo` (normalmente uno vigente)
- `permiso_trabajo` 1—N `aprobacion_permiso`
- `tipo_inspeccion` 1—N `inspeccion`; `inspeccion` 0..1 → `orden_trabajo` (la OT generada si da NO_APTO)
- `usuario` aparece como solicitante, asignado, aprobador o inspector

### Usuarios

```sql
CREATE TABLE usuario (
  id            BIGSERIAL PRIMARY KEY,
  email         VARCHAR(120) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  nombre        VARCHAR(120) NOT NULL,
  rol           VARCHAR(20)  NOT NULL CHECK (rol IN ('OPERADOR','SUPERVISOR','MANTENIMIENTO','HSE','ADMIN')),
  activo        BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
```

### Activos

```sql
CREATE TABLE ubicacion (
  id        BIGSERIAL PRIMARY KEY,
  codigo    VARCHAR(30)  NOT NULL UNIQUE,          -- ej. PIW, PIW-U100
  nombre    VARCHAR(120) NOT NULL,
  tipo      VARCHAR(10)  NOT NULL CHECK (tipo IN ('PLANTA','AREA','UNIDAD')),
  padre_id  BIGINT REFERENCES ubicacion(id)
);

CREATE TABLE equipo (
  id                BIGSERIAL PRIMARY KEY,
  tag               VARCHAR(30)  NOT NULL UNIQUE,  -- ej. P-101A
  nombre            VARCHAR(120) NOT NULL,
  tipo              VARCHAR(20)  NOT NULL CHECK (tipo IN ('BOMBA','COMPRESOR','INTERCAMBIADOR','RECIPIENTE','VALVULA_SEGURIDAD','MOTOR','OTRO')),
  fabricante        VARCHAR(80),
  modelo            VARCHAR(80),
  nro_serie         VARCHAR(80),
  criticidad        CHAR(1)      NOT NULL CHECK (criticidad IN ('A','B','C')),
  estado            VARCHAR(20)  NOT NULL CHECK (estado IN ('OPERATIVO','EN_MANTENIMIENTO','FUERA_DE_SERVICIO','BAJA')),
  ubicacion_id      BIGINT       NOT NULL REFERENCES ubicacion(id),
  fecha_instalacion DATE,
  version           BIGINT       NOT NULL DEFAULT 0,
  created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
  updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Historial del equipo: lo escriben los services, nunca la API directamente
CREATE TABLE equipo_evento (
  id          BIGSERIAL PRIMARY KEY,
  equipo_id   BIGINT      NOT NULL REFERENCES equipo(id),
  tipo        VARCHAR(30) NOT NULL CHECK (tipo IN ('ALTA','CAMBIO_ESTADO','TRASLADO','OT_CREADA','OT_CERRADA','INSPECCION_REGISTRADA','BAJA')),
  descripcion VARCHAR(500) NOT NULL,
  usuario_id  BIGINT      REFERENCES usuario(id),   -- null si lo generó un job
  ref_tipo    VARCHAR(30),                           -- ORDEN_TRABAJO, INSPECCION...
  ref_id      BIGINT,
  fecha       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_evento_equipo_fecha ON equipo_evento(equipo_id, fecha DESC);
```

### Mantenimiento

```sql
CREATE TABLE plan_preventivo (
  id               BIGSERIAL PRIMARY KEY,
  equipo_id        BIGINT       NOT NULL REFERENCES equipo(id),
  descripcion      VARCHAR(500) NOT NULL,
  frecuencia_dias  INT          NOT NULL CHECK (frecuencia_dias > 0),
  proxima_fecha    DATE         NOT NULL,
  requiere_permiso BOOLEAN      NOT NULL DEFAULT FALSE,
  activo           BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE orden_trabajo (
  id                 BIGSERIAL PRIMARY KEY,
  numero             VARCHAR(20)   NOT NULL UNIQUE,   -- OT-2026-00045
  tipo               VARCHAR(12)   NOT NULL CHECK (tipo IN ('CORRECTIVA','PREVENTIVA')),
  prioridad          VARCHAR(12)   NOT NULL CHECK (prioridad IN ('EMERGENCIA','ALTA','MEDIA','BAJA')),
  estado             VARCHAR(15)   NOT NULL CHECK (estado IN ('ABIERTA','ASIGNADA','EN_EJECUCION','EN_ESPERA','COMPLETADA','CERRADA','CANCELADA')),
  equipo_id          BIGINT        NOT NULL REFERENCES equipo(id),
  plan_preventivo_id BIGINT        REFERENCES plan_preventivo(id),
  descripcion        VARCHAR(1000) NOT NULL,
  requiere_permiso   BOOLEAN       NOT NULL DEFAULT FALSE,
  solicitante_id     BIGINT        NOT NULL REFERENCES usuario(id),
  asignado_a_id      BIGINT        REFERENCES usuario(id),
  fecha_programada   DATE,
  fecha_inicio       TIMESTAMPTZ,
  fecha_completada   TIMESTAMPTZ,
  fecha_cierre       TIMESTAMPTZ,
  comentario_cierre  VARCHAR(1000),
  horas_hombre       NUMERIC(6,2),
  motivo_espera      VARCHAR(500),
  version            BIGINT        NOT NULL DEFAULT 0,
  created_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
  updated_at         TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX ix_ot_estado ON orden_trabajo(estado);
CREATE INDEX ix_ot_asignado ON orden_trabajo(asignado_a_id);
-- Evita duplicar la preventiva del mismo plan para la misma fecha
CREATE UNIQUE INDEX ux_ot_plan_fecha ON orden_trabajo(plan_preventivo_id, fecha_programada)
  WHERE plan_preventivo_id IS NOT NULL;
```

### Permisos de trabajo

```sql
CREATE TABLE permiso_trabajo (
  id                      BIGSERIAL PRIMARY KEY,
  numero                  VARCHAR(20)   NOT NULL UNIQUE,   -- PT-2026-00012
  orden_trabajo_id        BIGINT        NOT NULL REFERENCES orden_trabajo(id),
  tipo                    VARCHAR(20)   NOT NULL CHECK (tipo IN ('FRIO','CALIENTE','ESPACIO_CONFINADO','ALTURA','ELECTRICO')),
  estado                  VARCHAR(25)   NOT NULL CHECK (estado IN ('BORRADOR','SOLICITADO','APROBADO_SUPERVISOR','ACTIVO','SUSPENDIDO','CERRADO','RECHAZADO','VENCIDO')),
  solicitante_id          BIGINT        NOT NULL REFERENCES usuario(id),
  valido_desde            TIMESTAMPTZ   NOT NULL,
  valido_hasta            TIMESTAMPTZ   NOT NULL,
  riesgos                 VARCHAR(1000) NOT NULL,
  medidas_control         VARCHAR(1000) NOT NULL,
  requiere_bloqueo        BOOLEAN       NOT NULL DEFAULT FALSE,   -- LOTO
  requiere_medicion_gases BOOLEAN       NOT NULL DEFAULT FALSE,
  motivo_suspension       VARCHAR(500),
  version                 BIGINT        NOT NULL DEFAULT 0,
  created_at              TIMESTAMPTZ   NOT NULL DEFAULT now(),
  CHECK (valido_hasta > valido_desde)
);

CREATE TABLE aprobacion_permiso (
  id           BIGSERIAL PRIMARY KEY,
  permiso_id   BIGINT       NOT NULL REFERENCES permiso_trabajo(id),
  etapa        VARCHAR(12)  NOT NULL CHECK (etapa IN ('SUPERVISOR','HSE')),
  aprobador_id BIGINT       NOT NULL REFERENCES usuario(id),
  decision     VARCHAR(10)  NOT NULL CHECK (decision IN ('APROBADO','RECHAZADO')),
  comentario   VARCHAR(500),
  fecha        TIMESTAMPTZ  NOT NULL DEFAULT now(),
  UNIQUE (permiso_id, etapa)
);

-- Opcional (etapa 5, si sobra tiempo)
CREATE TABLE medicion_gases (
  id         BIGSERIAL PRIMARY KEY,
  permiso_id BIGINT       NOT NULL REFERENCES permiso_trabajo(id),
  o2_pct     NUMERIC(4,1) NOT NULL,
  lel_pct    NUMERIC(4,1) NOT NULL,
  h2s_ppm    NUMERIC(6,1) NOT NULL,
  co_ppm     NUMERIC(6,1) NOT NULL,
  medido_por BIGINT       NOT NULL REFERENCES usuario(id),
  fecha      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
```

### Inspecciones y alertas

```sql
CREATE TABLE tipo_inspeccion (
  id                 BIGSERIAL PRIMARY KEY,
  nombre             VARCHAR(120) NOT NULL UNIQUE,   -- ej. Calibración de PSV
  frecuencia_dias    INT          NOT NULL CHECK (frecuencia_dias > 0),
  tipo_equipo_aplica VARCHAR(20)  NOT NULL,          -- mismo enum que equipo.tipo
  rol_responsable    VARCHAR(20)  NOT NULL CHECK (rol_responsable IN ('MANTENIMIENTO','HSE')),
  activo             BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE inspeccion (
  id                 BIGSERIAL PRIMARY KEY,
  equipo_id          BIGINT       NOT NULL REFERENCES equipo(id),
  tipo_inspeccion_id BIGINT       NOT NULL REFERENCES tipo_inspeccion(id),
  fecha_vencimiento  DATE         NOT NULL,
  estado             VARCHAR(12)  NOT NULL CHECK (estado IN ('PENDIENTE','REALIZADA','VENCIDA')),
  fecha_realizada    TIMESTAMPTZ,
  resultado          VARCHAR(25)  CHECK (resultado IN ('APTO','APTO_CON_OBSERVACIONES','NO_APTO')),
  inspector_id       BIGINT       REFERENCES usuario(id),
  observaciones      VARCHAR(1000),
  ot_generada_id     BIGINT       REFERENCES orden_trabajo(id),
  version            BIGINT       NOT NULL DEFAULT 0
);
CREATE INDEX ix_insp_venc ON inspeccion(estado, fecha_vencimiento);

CREATE TABLE alerta (
  id          BIGSERIAL PRIMARY KEY,
  tipo        VARCHAR(25)  NOT NULL CHECK (tipo IN ('INSPECCION_POR_VENCER','INSPECCION_VENCIDA','PERMISO_POR_VENCER','PERMISO_VENCIDO','OT_EMERGENCIA')),
  ref_tipo    VARCHAR(30)  NOT NULL,
  ref_id      BIGINT       NOT NULL,
  mensaje     VARCHAR(500) NOT NULL,
  rol_destino VARCHAR(20)  NOT NULL,
  leida       BOOLEAN      NOT NULL DEFAULT FALSE,
  fecha       TIMESTAMPTZ  NOT NULL DEFAULT now(),
  clave_dedup VARCHAR(120) NOT NULL UNIQUE   -- ej. INSP_30D:inspeccion:57
);
```

`clave_dedup` evita que el job diario cree la misma alerta dos veces.

## 6. Máquinas de estado y reglas de negocio

Las transiciones se implementan como métodos de la entidad que validan el estado actual y lanzan `TransicionInvalidaException` (HTTP 409) si no corresponde. No usar Spring Statemachine. Cada transición válida e inválida tiene su test unitario.

### Orden de trabajo

| Desde | Acción (endpoint) | Hacia | Quién | Condiciones |
|---|---|---|---|---|
| — | crear | ABIERTA | Operador, Supervisor, Mantenimiento, HSE | Equipo no dado de BAJA |
| ABIERTA | asignar | ASIGNADA | Supervisor | El asignado tiene rol MANTENIMIENTO y está activo |
| ASIGNADA | reasignar | ASIGNADA | Supervisor | Ídem |
| ASIGNADA | iniciar | EN_EJECUCION | Mantenimiento asignado | Si `requiere_permiso`, debe existir un permiso ACTIVO para la OT (regla R1) |
| EN_EJECUCION | pausar | EN_ESPERA | Mantenimiento asignado | `motivo_espera` obligatorio |
| EN_ESPERA | reanudar | EN_EJECUCION | Mantenimiento asignado | R1 de nuevo |
| EN_EJECUCION | completar | COMPLETADA | Mantenimiento asignado | `horas_hombre` > 0 y comentario |
| COMPLETADA | cerrar | CERRADA | Supervisor | Si hay permiso ACTIVO, se cierra junto con la OT |
| COMPLETADA | rechazar | EN_EJECUCION | Supervisor | Comentario obligatorio |
| ABIERTA, ASIGNADA | cancelar | CANCELADA | Supervisor | Motivo obligatorio |

Efectos sobre el equipo: al iniciar, el equipo pasa a EN_MANTENIMIENTO; al cerrar, vuelve a OPERATIVO salvo que el supervisor indique FUERA_DE_SERVICIO. Cada transición registra un `equipo_evento`.

### Permiso de trabajo

| Desde | Acción | Hacia | Quién | Condiciones |
|---|---|---|---|---|
| — | crear | BORRADOR | Mantenimiento | La OT está en ASIGNADA o EN_ESPERA y `requiere_permiso` = true |
| BORRADOR | solicitar | SOLICITADO | Solicitante | Riesgos y medidas completos; `valido_hasta` ≤ `valido_desde` + 12 h |
| SOLICITADO | aprobar (supervisor) | APROBADO_SUPERVISOR o ACTIVO | Supervisor ≠ solicitante | Pasa directo a ACTIVO si el tipo es FRIO o ELECTRICO (R2) |
| APROBADO_SUPERVISOR | aprobar (HSE) | ACTIVO | HSE ≠ solicitante | Solo tipos CALIENTE, ESPACIO_CONFINADO, ALTURA |
| SOLICITADO, APROBADO_SUPERVISOR | rechazar | RECHAZADO | Supervisor o HSE | Comentario obligatorio |
| ACTIVO | suspender | SUSPENDIDO | Supervisor o HSE | Motivo obligatorio; si la OT está EN_EJECUCION pasa a EN_ESPERA |
| SUSPENDIDO | reactivar | ACTIVO | HSE | Dentro de la validez |
| ACTIVO | cerrar | CERRADO | Solicitante o Supervisor | — |
| ACTIVO, SUSPENDIDO | (job) | VENCIDO | Sistema | `now()` > `valido_hasta` |

Cada aprobación o rechazo crea una fila en `aprobacion_permiso`.

### Inspección

| Desde | Acción | Hacia | Quién | Efecto |
|---|---|---|---|---|
| — | programar | PENDIENTE | HSE o job | `fecha_vencimiento` = hoy + `frecuencia_dias` |
| PENDIENTE, VENCIDA | registrar resultado | REALIZADA | Rol del `tipo_inspeccion` | Programa la siguiente; si NO_APTO crea OT (R4) |
| PENDIENTE | (job) | VENCIDA | Sistema | Alerta INSPECCION_VENCIDA |

### Reglas de negocio transversales

- **R1 — Sin permiso no se ejecuta:** una OT con `requiere_permiso` no puede pasar a EN_EJECUCION sin un permiso ACTIVO y dentro de su validez.
- **R2 — Doble firma por riesgo:** CALIENTE, ESPACIO_CONFINADO y ALTURA requieren aprobación de supervisor y de HSE; FRIO y ELECTRICO solo de supervisor.
- **R3 — Segregación:** nadie aprueba un permiso que él mismo solicitó.
- **R4 — No apto genera correctivo:** una inspección NO_APTO crea una OT CORRECTIVA con prioridad ALTA (EMERGENCIA si el equipo es criticidad A) y la vincula en `ot_generada_id`.
- **R5 — Preventivo idempotente:** el job crea una sola OT por plan y fecha (índice único `ux_ot_plan_fecha`) y mueve `proxima_fecha += frecuencia_dias`.
- **R6 — Equipo dado de baja:** no admite OTs, permisos ni inspecciones nuevas; dar de baja exige que no haya OTs abiertas.
- **R7 — Concurrencia:** las entidades con `version` devuelven 409 ante una modificación concurrente (`OptimisticLockException`).
- **R8 — Historial automático:** todo cambio relevante del equipo se registra en `equipo_evento` desde el service, en la misma transacción.

### Jobs programados

| Job | Frecuencia | Qué hace |
|---|---|---|
| `GenerarPreventivasJob` | Diario 05:00 | Crea OTs para planes con `proxima_fecha` ≤ hoy + 7 días |
| `VencimientoInspeccionesJob` | Diario 06:00 | Alertas a 30 y 7 días; marca VENCIDA las pasadas |
| `VencimientoPermisosJob` | Cada 15 min | Alerta a 1 h del vencimiento; marca VENCIDO |

Todos reciben el `Clock` inyectado y se pueden disparar a mano en tests.

## 7. API REST

Prefijo `/api`, JSON, autenticación con `Authorization: Bearer <jwt>` salvo en `/api/auth/login`. Las transiciones de estado son `POST` a un sub-recurso con verbo (`/iniciar`, `/aprobar`), no `PATCH` del campo `estado`.

### Auth y usuarios

| Método | Ruta | Rol |
|---|---|---|
| POST | `/api/auth/login` | Público (devuelve access token, 60 min) |
| GET | `/api/auth/me` | Autenticado |
| GET, POST | `/api/usuarios` | Admin |
| PATCH | `/api/usuarios/{id}` | Admin (rol, activo) |

### Ubicaciones y equipos

| Método | Ruta | Rol |
|---|---|---|
| GET | `/api/ubicaciones` (árbol) | Todos |
| GET | `/api/ubicaciones/{id}` | Todos |
| POST, PUT | `/api/ubicaciones[/{id}]` | Supervisor, Admin |
| DELETE | `/api/ubicaciones/{id}` (solo si no tiene hijas ni equipos) | Supervisor, Admin |
| GET | `/api/equipos?tipo=&estado=&criticidad=&ubicacionId=&q=&page=&size=&sort=` | Todos |
| GET | `/api/equipos/{id}` | Todos |
| POST, PUT | `/api/equipos[/{id}]` | Supervisor, Admin |
| POST | `/api/equipos/{id}/baja` | Supervisor |
| GET | `/api/equipos/{id}/historial?page=` | Todos |

### Órdenes de trabajo y planes

| Método | Ruta | Rol |
|---|---|---|
| GET | `/api/ordenes?estado=&tipo=&prioridad=&equipoId=&asignadoA=&page=` | Todos |
| GET | `/api/ordenes/mias` | Mantenimiento |
| GET | `/api/ordenes/{id}` | Todos |
| POST | `/api/ordenes` | Operador, Supervisor, Mantenimiento, HSE |
| POST | `/api/ordenes/{id}/asignar` `{usuarioId}` | Supervisor |
| POST | `/api/ordenes/{id}/iniciar` | Mantenimiento asignado |
| POST | `/api/ordenes/{id}/pausar` `{motivo}` | Mantenimiento asignado |
| POST | `/api/ordenes/{id}/reanudar` | Mantenimiento asignado |
| POST | `/api/ordenes/{id}/completar` `{horasHombre, comentario}` | Mantenimiento asignado |
| POST | `/api/ordenes/{id}/cerrar` `{estadoEquipo?}` | Supervisor |
| POST | `/api/ordenes/{id}/rechazar` `{comentario}` | Supervisor |
| POST | `/api/ordenes/{id}/cancelar` `{motivo}` | Supervisor |
| GET, POST, PUT | `/api/planes-preventivos[/{id}]` | Supervisor |

### Permisos de trabajo

| Método | Ruta | Rol |
|---|---|---|
| GET | `/api/permisos?estado=&tipo=&page=` | Todos |
| GET | `/api/permisos/pendientes` (bandeja según el rol) | Supervisor, HSE |
| GET | `/api/permisos/{id}` (con aprobaciones) | Todos |
| POST | `/api/permisos` | Mantenimiento |
| PUT | `/api/permisos/{id}` (solo BORRADOR) | Solicitante |
| POST | `/api/permisos/{id}/solicitar` | Solicitante |
| POST | `/api/permisos/{id}/aprobar` `{comentario?}` | Supervisor o HSE según etapa |
| POST | `/api/permisos/{id}/rechazar` `{comentario}` | Supervisor o HSE |
| POST | `/api/permisos/{id}/suspender` `{motivo}` | Supervisor, HSE |
| POST | `/api/permisos/{id}/reactivar` | HSE |
| POST | `/api/permisos/{id}/cerrar` | Solicitante, Supervisor |

### Inspecciones y alertas

| Método | Ruta | Rol |
|---|---|---|
| GET, POST, PUT | `/api/tipos-inspeccion[/{id}]` | HSE (GET: todos) |
| GET | `/api/inspecciones?estado=&equipoId=&venceAntesDe=&page=` | Todos |
| POST | `/api/inspecciones` (programar) | HSE |
| POST | `/api/inspecciones/{id}/resultado` `{resultado, observaciones}` | Rol responsable |
| GET | `/api/alertas?leida=false` (las del rol del usuario) | Autenticado |
| POST | `/api/alertas/{id}/leer` | Autenticado |
| GET | `/api/dashboard/resumen` (OTs por estado, permisos activos, inspecciones vencidas) | Supervisor, HSE |

### Códigos de respuesta

| Código | Cuándo |
|---|---|
| 400 | Validación de request (Bean Validation), con lista de campos en `ProblemDetail.errors` |
| 401 | Sin token o token inválido |
| 403 | Rol sin permiso o no es el asignado / solicitante |
| 404 | Recurso inexistente |
| 409 | Transición inválida, regla de negocio violada o conflicto de versión |

Ejemplo de error:

```json
{
  "type": "https://sparks.local/errores/regla-negocio",
  "title": "Regla de negocio violada",
  "status": 409,
  "detail": "La OT-2026-00045 requiere un permiso de trabajo ACTIVO para iniciar",
  "codigo": "R1_PERMISO_REQUERIDO"
}
```

## 8. Estrategia de testing

Tres niveles, con la mayor parte del esfuerzo en las reglas de dominio. Meta: 80 % de cobertura de líneas en los paquetes de dominio y services (JaCoCo), sin perseguir el número en controllers y configuración.

| Nivel | Herramientas | Qué cubre |
|---|---|---|
| Unitario | JUnit 5, AssertJ, Mockito | Transiciones de estado de OT, permiso e inspección; reglas R1 a R6; cálculo de fechas con `Clock` fijo |
| Slice web | `@WebMvcTest` + `spring-security-test` | Validaciones, códigos HTTP, formato `ProblemDetail`, 401/403 por rol |
| Integración | `@SpringBootTest` + Testcontainers (PostgreSQL) | Migraciones Flyway, repositorios y Specifications, flujos completos, jobs, lock optimista |

**Tests de integración obligatorios (los que se muestran en la entrevista)**
1. Flujo feliz de trabajo en caliente: crear OT → asignar → crear permiso CALIENTE → solicitar → aprueba supervisor → aprueba HSE → iniciar OT → completar → cerrar (OT y permiso cerrados, equipo OPERATIVO, historial con todos los eventos).
2. R1: iniciar una OT que requiere permiso sin permiso ACTIVO devuelve 409 con `codigo = R1_PERMISO_REQUERIDO`.
3. R2: un permiso FRIO queda ACTIVO con una sola firma; uno de ESPACIO_CONFINADO no.
4. R3: el solicitante que intenta aprobar su propio permiso recibe 403.
5. R4: registrar una inspección NO_APTO sobre un equipo de criticidad A crea una OT CORRECTIVA EMERGENCIA vinculada.
6. R5: correr `GenerarPreventivasJob` dos veces el mismo día crea una sola OT por plan.
7. Vencimientos: con el `Clock` adelantado, el job marca VENCIDO el permiso y crea la alerta una sola vez.
8. Concurrencia: dos actualizaciones con la misma `version` → la segunda recibe 409.
9. Seguridad: un OPERADOR no puede asignar una OT (403); un MANTENIMIENTO no puede iniciar una OT asignada a otro (403).

**Convenciones**
- Nombres de test en español y descriptivos: `iniciar_sinPermisoActivo_lanzaReglaNegocio()`.
- Un contenedor PostgreSQL compartido por toda la suite (`@ServiceConnection` + contenedor estático).
- Datos de test con builders o fixtures propios, no con el seed de demo.
- Ningún test depende de `LocalDate.now()`: siempre `Clock` fijo.
- Unitarios y slice terminan en `*Test` (Surefire); integración termina en `*IT` (Failsafe).

## 9. Plan por etapas

Nueve etapas: con la 6 terminada está el MVP completo; la 7 y la 8 lo dejan presentable. Cada etapa termina con `./mvnw verify` en verde, un commit (o PR) y el README actualizado. A Claude Code pedile **una etapa por vez**.

### Etapa 0 — Base del proyecto
- [x] Proyecto Spring Boot 3 / Java 21 / Maven con las dependencias de la sección 2 (salvo Security, ver nota).
- [x] `docker-compose.yml` con PostgreSQL 16 (Mailpit omitido: no hay mails en el MVP).
- [x] Perfiles `dev` y `test`; configuración por variables de entorno.
- [x] Flyway con `V1__usuarios.sql`.
- [x] `@RestControllerAdvice` con `ProblemDetail` y excepciones base.
- [x] Bean `Clock` configurable.
- [x] Base de tests con Testcontainers y un test de contexto.
- [x] GitHub Actions corriendo `./mvnw verify`.

> **Nota de diseño:** Spring Security y JWT entran en la Etapa 2. Agregarlos antes bloquea todos los endpoints con el login por defecto y obligaría a una config "permitir todo" provisoria en la Etapa 1. La clase base de auditoría (`created_at`/`updated_at`/`@Version`) se crea en la Etapa 1 con `equipo`, su primer uso.

**Hecho cuando:** `docker compose up -d && ./mvnw verify` pasa desde un clon limpio y el CI está en verde.

### Etapa 1 — Activos
- [x] Migración `V2__activos.sql` (ubicacion, equipo, equipo_evento).
- [x] CRUD de ubicaciones con árbol jerárquico (jerarquía validada en la entidad; solo se elimina una ubicación sin hijas ni equipos).
- [ ] CRUD de equipos con DTOs, validaciones y MapStruct.
- [ ] Filtros y paginación con Specifications.
- [ ] Baja de equipo (R6) e historial (`equipo_evento`, R8).
- [ ] Swagger UI.
- [ ] Regla JaCoCo del 80 % sobre dominio y services.

**Hecho cuando:** se pueden crear, filtrar y dar de baja equipos; tag duplicado → 409; historial muestra ALTA, CAMBIO_ESTADO, TRASLADO y BAJA.

### Etapa 2 — Seguridad
- [ ] Login con JWT (firma HS256, secreto por variable de entorno, 60 min).
- [ ] Filtro JWT, `SecurityFilterChain` stateless, CORS para el frontend.
- [ ] `@PreAuthorize` en los services de la etapa 1 según la sección 4.
- [ ] Gestión de usuarios (Admin) y usuario admin inicial por migración.
- [ ] Tests 401/403 por rol.

**Hecho cuando:** sin token todo devuelve 401 salvo login; un operador no puede crear equipos (403).

### Etapa 3 — Órdenes de trabajo
- [ ] Migración de `orden_trabajo` (sin `plan_preventivo_id` todavía o con FK nullable).
- [ ] Numeración `OT-AAAA-NNNNN` con secuencia de PostgreSQL.
- [ ] Transiciones de la sección 6 como métodos de dominio (sin R1 todavía).
- [ ] Efectos sobre el estado del equipo y `equipo_evento`.
- [ ] Lock optimista (R7) y `/api/ordenes/mias`.
- [ ] Tests unitarios de cada transición válida e inválida.

**Hecho cuando:** el ciclo ABIERTA → CERRADA funciona por API respetando roles, y una transición inválida devuelve 409.

### Etapa 4 — Mantenimiento preventivo
- [ ] Migración `plan_preventivo` e índice `ux_ot_plan_fecha`.
- [ ] CRUD de planes.
- [ ] `GenerarPreventivasJob` con `@Scheduled` (R5).
- [ ] Test del job con `Clock` fijo, corrido dos veces.

**Hecho cuando:** adelantando el `Clock`, el job genera las preventivas correctas sin duplicar.

### Etapa 5 — Permisos de trabajo
- [ ] Migración de `permiso_trabajo` y `aprobacion_permiso`.
- [ ] Flujo completo con R2 y R3; bandeja `/api/permisos/pendientes` por rol.
- [ ] R1 en `iniciar` y `reanudar` de la OT; suspensión que pausa la OT.
- [ ] `VencimientoPermisosJob`.
- [ ] Tests de integración 1 a 4 de la sección 8.
- [ ] Opcional: `medicion_gases` obligatoria antes de aprobar si `requiere_medicion_gases`.

**Hecho cuando:** el flujo de trabajo en caliente pasa de punta a punta y R1, R2 y R3 tienen tests.

### Etapa 6 — Inspecciones y alertas (MVP completo)
- [ ] Migración de `tipo_inspeccion`, `inspeccion` y `alerta`.
- [ ] Programar y registrar inspecciones; reprogramación automática.
- [ ] R4: NO_APTO crea la OT correctiva.
- [ ] `VencimientoInspeccionesJob` con alertas a 30 y 7 días, deduplicadas.
- [ ] `/api/alertas` por rol y `/api/dashboard/resumen`.
- [ ] Tests de integración 5 a 9.

**Hecho cuando:** todos los tests de la sección 8 pasan.

### Etapa 7 — Frontend simple
- [ ] React + Vite + TypeScript en `/frontend`; cliente HTTP con interceptor JWT.
- [ ] Pantallas: login; equipos (lista con filtros + detalle con historial); tablero de OTs por estado; bandeja de permisos pendientes; alertas.
- [ ] Botones de acción según el rol del usuario logueado.

**Hecho cuando:** se puede demostrar el flujo de trabajo en caliente entrando con los cuatro usuarios demo.

### Etapa 8 — Pulido para mostrar
- [ ] Seed de demo en perfil `demo` (sección 10).
- [ ] Dockerfile multi-stage del backend y del frontend; `docker compose up` levanta todo.
- [ ] README: qué es, diagrama ER, cómo correrlo, usuarios demo, capturas, decisiones de diseño.
- [ ] Badge de CI y reporte de cobertura.
- [ ] Opcional: deploy en Railway o Render.

**Hecho cuando:** alguien que no conoce el proyecto lo levanta en menos de 5 minutos siguiendo el README.

## 10. Datos de demo y uso con Claude Code

### Datos de demo (perfil `demo`)

Una planta ficticia con suficientes datos para que cada pantalla muestre algo. Se cargan con una migración repetible `R__demo_data.sql` en `db/demo`, activada solo en el perfil `demo`.

- **Ubicaciones:** Planta Ingeniero White (`PIW`) → áreas Producción, Servicios Auxiliares y Tanques → unidades U-100 Etileno, U-200 Polietileno, U-300 Agua de enfriamiento, U-400 Vapor.
- **Equipos (unos 30):** bombas `P-101A/B`, `P-102`, `P-301A/B`; compresores `K-201`, `K-202`; intercambiadores `E-105`, `E-305`; recipientes `V-110`, `T-401`; válvulas `PSV-110`, `PSV-201`… con criticidades A, B y C mezcladas.
- **Usuarios** (contraseña `demo1234`):

| Email | Rol |
|---|---|
| operador@planta.demo | OPERADOR |
| supervisor@planta.demo | SUPERVISOR |
| mantenimiento@planta.demo | MANTENIMIENTO |
| mantenimiento2@planta.demo | MANTENIMIENTO |
| hse@planta.demo | HSE |
| admin@planta.demo | ADMIN |

- **Estado inicial:** OTs en todos los estados; un permiso CALIENTE esperando la firma de HSE; un permiso ACTIVO; dos inspecciones vencidas y tres por vencer en menos de 30 días; cinco planes preventivos.

### Cómo usar este doc con Claude Code
1. Este doc vive en el repo como `docs/SPEC.md`.
2. `CLAUDE.md` en la raíz apunta a esta especificación.
3. Pedí las etapas de a una: "Implementá la Etapa 1 de `docs/SPEC.md`. Antes de escribir código, mostrame el plan de archivos".
4. Al terminar cada etapa, pedí que marque los checkboxes en `docs/SPEC.md` y que corra `./mvnw verify`.
5. Si cambiás una decisión de diseño, actualizá primero la especificación y después el código.
