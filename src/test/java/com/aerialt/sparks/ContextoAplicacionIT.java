package com.aerialt.sparks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Test de humo: el contexto levanta contra PostgreSQL real y Flyway aplica las migraciones.
 */
@IntegracionTest
class ContextoAplicacionIT {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    Clock clock;

    @Test
    void flyway_aplicaV1_yCreaTablaUsuario() {
        Integer versionesV1 = jdbc.queryForObject(
                "SELECT count(*) FROM flyway_schema_history WHERE version = '1' AND success", Integer.class);
        Integer tablas = jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.tables WHERE table_name = 'usuario'", Integer.class);

        assertThat(versionesV1).isEqualTo(1);
        assertThat(tablas).isEqualTo(1);
    }

    @Test
    void flyway_aplicaV2_yCreaTablasDeActivos() {
        Integer tablas = jdbc.queryForObject("""
                SELECT count(*) FROM information_schema.tables
                WHERE table_name IN ('ubicacion', 'equipo', 'equipo_evento')
                """, Integer.class);

        assertThat(tablas).isEqualTo(3);
    }

    @Test
    void usuario_conRolInexistente_loRechazaElCheck() {
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO usuario (email, password_hash, nombre, rol) VALUES (?, ?, ?, ?)",
                "x@sparks.test", "hash", "Rol inválido", "GERENTE"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void clock_enTests_esElFijo() {
        assertThat(clock.instant()).isEqualTo(ClockFijoConfig.AHORA);
    }
}
