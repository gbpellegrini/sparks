-- Etapa 1: activos (ubicaciones jerárquicas, equipos e historial de equipos)

CREATE TABLE ubicacion (
    id        BIGSERIAL PRIMARY KEY,
    codigo    VARCHAR(30)  NOT NULL UNIQUE,          -- ej. PIW, PIW-U100
    nombre    VARCHAR(120) NOT NULL,
    tipo      VARCHAR(10)  NOT NULL CHECK (tipo IN ('PLANTA','AREA','UNIDAD')),
    padre_id  BIGINT REFERENCES ubicacion(id)
);
CREATE INDEX ix_ubicacion_padre ON ubicacion(padre_id);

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
CREATE INDEX ix_equipo_ubicacion ON equipo(ubicacion_id);

-- Historial del equipo: lo escriben los services, nunca la API directamente
CREATE TABLE equipo_evento (
    id          BIGSERIAL PRIMARY KEY,
    equipo_id   BIGINT       NOT NULL REFERENCES equipo(id),
    tipo        VARCHAR(30)  NOT NULL CHECK (tipo IN ('ALTA','CAMBIO_ESTADO','TRASLADO','OT_CREADA','OT_CERRADA','INSPECCION_REGISTRADA','BAJA')),
    descripcion VARCHAR(500) NOT NULL,
    usuario_id  BIGINT       REFERENCES usuario(id),   -- null si lo generó un job
    ref_tipo    VARCHAR(30),                            -- ORDEN_TRABAJO, INSPECCION...
    ref_id      BIGINT,
    fecha       TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_evento_equipo_fecha ON equipo_evento(equipo_id, fecha DESC);
