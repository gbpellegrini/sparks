package com.aerialt.sparks.ubicaciones;

import org.springframework.test.util.ReflectionTestUtils;

/**
 * Ubicaciones armadas para tests unitarios (sin base). Pasan por {@link Ubicacion#crear},
 * así que respetan la jerarquía; el id se fija a mano porque no hay base que lo genere.
 */
public final class UbicacionFixtures {

    private UbicacionFixtures() {
    }

    public static Ubicacion planta(long id) {
        return conId(Ubicacion.crear("PIW", "Planta Ingeniero White", TipoUbicacion.PLANTA, null), id);
    }

    public static Ubicacion area(long id, String codigo, Ubicacion planta) {
        return conId(Ubicacion.crear(codigo, "Área " + codigo, TipoUbicacion.AREA, planta), id);
    }

    public static Ubicacion unidad(long id, String codigo, Ubicacion area) {
        return conId(Ubicacion.crear(codigo, "Unidad " + codigo, TipoUbicacion.UNIDAD, area), id);
    }

    private static Ubicacion conId(Ubicacion ubicacion, long id) {
        ReflectionTestUtils.setField(ubicacion, "id", id);
        return ubicacion;
    }
}
