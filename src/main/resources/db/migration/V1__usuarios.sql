-- Etapa 0: usuarios del sistema (un rol por usuario)
CREATE TABLE usuario (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    nombre        VARCHAR(120) NOT NULL,
    rol           VARCHAR(20)  NOT NULL CHECK (rol IN ('OPERADOR','SUPERVISOR','MANTENIMIENTO','HSE','ADMIN')),
    activo        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
