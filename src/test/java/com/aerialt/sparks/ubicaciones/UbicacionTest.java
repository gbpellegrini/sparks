package com.aerialt.sparks.ubicaciones;

import static com.aerialt.sparks.ubicaciones.UbicacionFixtures.area;
import static com.aerialt.sparks.ubicaciones.UbicacionFixtures.planta;
import static com.aerialt.sparks.ubicaciones.UbicacionFixtures.unidad;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.aerialt.sparks.common.error.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Reglas de jerarquía PLANTA → AREA → UNIDAD, sin Spring ni base.
 */
class UbicacionTest {

    private final Ubicacion planta = planta(1);
    private final Ubicacion area = area(2, "PIW-PROD", planta);
    private final Ubicacion unidad = unidad(3, "PIW-U100", area);

    @Test
    void crear_plantaSinPadre_esValida() {
        Ubicacion nueva = Ubicacion.crear("PIW2", "Otra planta", TipoUbicacion.PLANTA, null);

        assertThat(nueva.getPadre()).isNull();
        assertThat(nueva.getTipo()).isEqualTo(TipoUbicacion.PLANTA);
    }

    @Test
    void crear_areaBajoPlanta_yUnidadBajoArea_sonValidas() {
        assertThat(area.getPadre()).isSameAs(planta);
        assertThat(unidad.getPadre()).isSameAs(area);
    }

    @Test
    void crear_plantaConPadre_lanzaJerarquiaInvalida() {
        assertJerarquiaInvalida(() -> Ubicacion.crear("X", "X", TipoUbicacion.PLANTA, planta));
    }

    @ParameterizedTest
    @EnumSource(value = TipoUbicacion.class, names = {"AREA", "UNIDAD"})
    void crear_sinPadreCuandoLoRequiere_lanzaJerarquiaInvalida(TipoUbicacion tipo) {
        assertJerarquiaInvalida(() -> Ubicacion.crear("X", "X", tipo, null));
    }

    @Test
    void crear_areaBajoArea_lanzaJerarquiaInvalida() {
        assertJerarquiaInvalida(() -> Ubicacion.crear("X", "X", TipoUbicacion.AREA, area));
    }

    @Test
    void crear_unidadBajoPlanta_lanzaJerarquiaInvalida() {
        assertJerarquiaInvalida(() -> Ubicacion.crear("X", "X", TipoUbicacion.UNIDAD, planta));
    }

    @Test
    void crear_unidadBajoUnidad_lanzaJerarquiaInvalida() {
        assertJerarquiaInvalida(() -> Ubicacion.crear("X", "X", TipoUbicacion.UNIDAD, unidad));
    }

    @Test
    void modificar_datosYPadreValidos_actualizaTodo() {
        Ubicacion otraArea = area(4, "PIW-SERV", planta);

        unidad.modificar("PIW-U101", "Etileno II", TipoUbicacion.UNIDAD, otraArea, false);

        assertThat(unidad.getCodigo()).isEqualTo("PIW-U101");
        assertThat(unidad.getNombre()).isEqualTo("Etileno II");
        assertThat(unidad.getPadre()).isSameAs(otraArea);
    }

    @Test
    void modificar_cambiarTipoSinHijos_esValido() {
        unidad.modificar("PIW-U100", "Ahora es área", TipoUbicacion.AREA, planta, false);

        assertThat(unidad.getTipo()).isEqualTo(TipoUbicacion.AREA);
    }

    @Test
    void modificar_cambiarTipoConHijos_lanzaJerarquiaInvalida() {
        assertJerarquiaInvalida(() -> area.modificar("PIW-PROD", "Producción", TipoUbicacion.UNIDAD, area(9, "X", planta), true));
        assertThat(area.getTipo()).isEqualTo(TipoUbicacion.AREA);
    }

    @Test
    void modificar_padreInvalido_lanzaJerarquiaInvalidaYNoCambiaNada() {
        assertJerarquiaInvalida(() -> unidad.modificar("NUEVO", "Nuevo", TipoUbicacion.UNIDAD, planta, false));
        assertThat(unidad.getCodigo()).isEqualTo("PIW-U100");
        assertThat(unidad.getPadre()).isSameAs(area);
    }

    private static void assertJerarquiaInvalida(org.assertj.core.api.ThrowableAssert.ThrowingCallable accion) {
        assertThatThrownBy(accion)
                .isInstanceOf(ReglaNegocioException.class)
                .extracting("codigo").isEqualTo("JERARQUIA_INVALIDA");
    }
}
