package com.aerialt.sparks.security;

/** Roles del sistema. Un usuario tiene uno solo (ver matriz de permisos en docs/SPEC.md, sección 4). */
public enum Rol {
    OPERADOR,
    SUPERVISOR,
    MANTENIMIENTO,
    HSE,
    ADMIN
}
