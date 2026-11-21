package com.aerialt.sparks.equipos;

import static com.aerialt.sparks.ubicaciones.UbicacionFixtures.area;
import static com.aerialt.sparks.ubicaciones.UbicacionFixtures.planta;
import static com.aerialt.sparks.ubicaciones.UbicacionFixtures.unidad;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import com.aerialt.sparks.common.error.ReglaNegocioException;
import com.aerialt.sparks.ubicaciones.Ubicacion;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

/** Reglas de dominio de Equipo, sin Spring ni base. */
class EquipoTest {

    private static final Instant AHORA = Instant.parse("2026-03-15T12:00:00Z");
    private static final Instant DESPUES = AHORA.plusSeconds(3600);

    private final Ubicacion planta = planta(1);
    private final Ubicacion area = area(2, "PIW-PROD", planta);
    private final Ubicacion u100 = unidad(3, "PIW-U100", area);
    private final Ubicacion u200 = unidad(4, "PIW-U200", area);

    private final DatosEquipo datos = new DatosEquipo(
            "Bomba de alimentación", TipoEquipo.BOMBA, "KSB", "Etanorm", "SN-1",
            Criticidad.A, null);

    // ---------- Creación ----------

    @Test
    void crear_enUnaUnidad_arrancaOperativoConElTagEnMayusculas() {
        // Act
        Equipo equipo = Equipo.crear(" p-101a ", datos, u100, AHORA);

        // Assert
        assertThat(equipo.getEstado()).isEqualTo(EstadoEquipo.OPERATIVO);
        assertThat(equipo.getTag()).isEqualTo("P-101A");
        assertThat(equipo.getUbicacion()).isSameAs(u100);
        assertThat(equipo.getCreatedAt()).isEqualTo(AHORA);
    }

    @Test
    void crear_enUnArea_lanzaUbicacionInvalida() {
        assertRegla(() -> Equipo.crear("P-101A", datos, area, AHORA), "UBICACION_INVALIDA");
    }

    // ---------- Cambio de estado ----------

    @Test
    void cambiarEstado_aFueraDeServicio_cambiaYActualizaLaFecha() {
        // Arrange
        Equipo equipo = Equipo.crear("P-101A", datos, u100, AHORA);

        // Act
        equipo.cambiarEstado(EstadoEquipo.FUERA_DE_SERVICIO, DESPUES);

        // Assert
        assertThat(equipo.getEstado()).isEqualTo(EstadoEquipo.FUERA_DE_SERVICIO);
        assertThat(equipo.getUpdatedAt()).isEqualTo(DESPUES);
    }

    @Test
    void cambiarEstado_aBaja_lanzaCambioEstadoInvalido() {
        Equipo equipo = Equipo.crear("P-101A", datos, u100, AHORA);

        assertRegla(() -> equipo.cambiarEstado(EstadoEquipo.BAJA, DESPUES), "CAMBIO_ESTADO_INVALIDO");
    }

    @Test
    void cambiarEstado_aEnMantenimiento_lanzaCambioEstadoInvalido() {
        Equipo equipo = Equipo.crear("P-101A", datos, u100, AHORA);

        assertRegla(() -> equipo.cambiarEstado(EstadoEquipo.EN_MANTENIMIENTO, DESPUES), "CAMBIO_ESTADO_INVALIDO");
    }

    @Test
    void cambiarEstado_alMismoEstado_lanzaCambioEstadoInvalido() {
        Equipo equipo = Equipo.crear("P-101A", datos, u100, AHORA); // ya está OPERATIVO

        assertRegla(() -> equipo.cambiarEstado(EstadoEquipo.OPERATIVO, DESPUES), "CAMBIO_ESTADO_INVALIDO");
    }

    // ---------- Traslado ----------

    @Test
    void trasladar_aOtraUnidad_cambiaLaUbicacion() {
        // Arrange
        Equipo equipo = Equipo.crear("P-101A", datos, u100, AHORA);

        // Act
        equipo.trasladar(u200, DESPUES);

        // Assert
        assertThat(equipo.getUbicacion()).isSameAs(u200);
        assertThat(equipo.getUpdatedAt()).isEqualTo(DESPUES);
    }

    @Test
    void trasladar_aLaMismaUnidad_lanzaTrasladoInvalido() {
        Equipo equipo = Equipo.crear("P-101A", datos, u100, AHORA);

        assertRegla(() -> equipo.trasladar(u100, DESPUES), "TRASLADO_INVALIDO");
    }

    @Test
    void trasladar_aUnArea_lanzaUbicacionInvalida() {
        Equipo equipo = Equipo.crear("P-101A", datos, u100, AHORA);

        assertRegla(() -> equipo.trasladar(area, DESPUES), "UBICACION_INVALIDA");
    }

    // ---------- Baja ----------

    @Test
    void darDeBaja_equipoOperativo_quedaEnBaja() {
        // Arrange
        Equipo equipo = Equipo.crear("P-101A", datos, u100, AHORA);

        // Act
        equipo.darDeBaja(DESPUES);

        // Assert
        assertThat(equipo.getEstado()).isEqualTo(EstadoEquipo.BAJA);
        assertThat(equipo.estaDadoDeBaja()).isTrue();
    }

    @Test
    void darDeBaja_dosVeces_lanzaEquipoDadoDeBaja() {
        // Arrange: el equipo ya está dado de baja
        Equipo equipo = Equipo.crear("P-101A", datos, u100, AHORA);
        equipo.darDeBaja(DESPUES);

        // Act + Assert
        assertRegla(() -> equipo.darDeBaja(DESPUES), "EQUIPO_DADO_DE_BAJA");
    }

    @Test
    void modificar_equipoDadoDeBaja_lanzaEquipoDadoDeBaja() {
        Equipo equipo = Equipo.crear("P-101A", datos, u100, AHORA);
        equipo.darDeBaja(DESPUES);

        assertRegla(() -> equipo.modificar(datos, DESPUES), "EQUIPO_DADO_DE_BAJA");
    }

    @Test
    void trasladar_equipoDadoDeBaja_lanzaEquipoDadoDeBaja() {
        Equipo equipo = Equipo.crear("P-101A", datos, u100, AHORA);
        equipo.darDeBaja(DESPUES);

        assertRegla(() -> equipo.trasladar(u200, DESPUES), "EQUIPO_DADO_DE_BAJA");
    }

    // ---------- Auxiliar ----------

    /** Verifica que la acción lance ReglaNegocioException con el código esperado. */
    private static void assertRegla(ThrowingCallable accion, String codigoEsperado) {
        assertThatThrownBy(accion)
                .isInstanceOf(ReglaNegocioException.class)
                .extracting("codigo")
                .isEqualTo(codigoEsperado);
    }
}
