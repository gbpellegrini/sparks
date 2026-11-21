package com.aerialt.sparks.ubicaciones;

import static com.aerialt.sparks.ubicaciones.UbicacionFixtures.area;
import static com.aerialt.sparks.ubicaciones.UbicacionFixtures.planta;
import static com.aerialt.sparks.ubicaciones.UbicacionFixtures.unidad;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import com.aerialt.sparks.common.error.RecursoNoEncontradoException;
import com.aerialt.sparks.common.error.ReglaNegocioException;
import com.aerialt.sparks.ubicaciones.dto.UbicacionArbolResponse;
import com.aerialt.sparks.ubicaciones.dto.UbicacionRequest;
import com.aerialt.sparks.ubicaciones.dto.UbicacionResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Service con el repositorio mockeado y el mapper real que genera MapStruct.
 */
@ExtendWith(MockitoExtension.class)
class UbicacionServiceTest {

    @Mock
    UbicacionRepository repository;

    UbicacionService service;

    @BeforeEach
    void setUp() {
        service = new UbicacionService(repository, new UbicacionMapperImpl());
    }

    @Test
    void arbol_anidaLosTresNivelesOrdenadosPorCodigo() {
        Ubicacion planta = planta(1);
        Ubicacion servicios = area(2, "PIW-SERV", planta);
        Ubicacion produccion = area(3, "PIW-PROD", planta);
        Ubicacion u200 = unidad(4, "PIW-U200", produccion);
        Ubicacion u100 = unidad(5, "PIW-U100", produccion);
        when(repository.findAll()).thenReturn(List.of(u200, servicios, planta, u100, produccion));

        List<UbicacionArbolResponse> arbol = service.arbol();

        assertThat(arbol).singleElement().satisfies(raiz -> {
            assertThat(raiz.codigo()).isEqualTo("PIW");
            assertThat(raiz.hijos()).extracting(UbicacionArbolResponse::codigo).containsExactly("PIW-PROD", "PIW-SERV");
            assertThat(raiz.hijos().get(0).hijos()).extracting(UbicacionArbolResponse::codigo)
                    .containsExactly("PIW-U100", "PIW-U200");
            assertThat(raiz.hijos().get(1).hijos()).isEmpty();
        });
    }

    @Test
    void crear_conPadreValido_guardaYDevuelvePadreId() {
        Ubicacion planta = planta(1);
        when(repository.findById(1L)).thenReturn(Optional.of(planta));
        when(repository.save(any(Ubicacion.class))).thenAnswer(inv -> inv.getArgument(0));

        UbicacionResponse creada = service.crear(new UbicacionRequest("PIW-PROD", "Producción", TipoUbicacion.AREA, 1L));

        assertThat(creada.codigo()).isEqualTo("PIW-PROD");
        assertThat(creada.padreId()).isEqualTo(1L);
    }

    @Test
    void crear_codigoDuplicado_lanzaReglaNegocioYNoGuarda() {
        when(repository.existsByCodigo("PIW")).thenReturn(true);

        assertThatThrownBy(() -> service.crear(new UbicacionRequest("PIW", "Planta", TipoUbicacion.PLANTA, null)))
                .isInstanceOf(ReglaNegocioException.class)
                .extracting("codigo").isEqualTo("CODIGO_DUPLICADO");
        verify(repository, never()).save(any());
    }

    @Test
    void crear_padreInexistente_lanzaRecursoNoEncontrado() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.crear(new UbicacionRequest("X", "X", TipoUbicacion.AREA, 99L)))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void modificar_codigoDeOtraUbicacion_lanzaCodigoDuplicado() {
        when(repository.findById(2L)).thenReturn(Optional.of(area(2, "PIW-PROD", planta(1))));
        when(repository.existsByCodigoAndIdNot("PIW-SERV", 2L)).thenReturn(true);

        assertThatThrownBy(() -> service.modificar(2L, new UbicacionRequest("PIW-SERV", "X", TipoUbicacion.AREA, 1L)))
                .isInstanceOf(ReglaNegocioException.class)
                .extracting("codigo").isEqualTo("CODIGO_DUPLICADO");
    }

    @Test
    void modificar_cambiarTipoConHijos_lanzaJerarquiaInvalida() {
        Ubicacion planta = planta(1);
        Ubicacion area = area(2, "PIW-PROD", planta);
        when(repository.findById(2L)).thenReturn(Optional.of(area));
        when(repository.findById(3L)).thenReturn(Optional.of(area(3, "PIW-SERV", planta)));
        when(repository.existsByPadreId(2L)).thenReturn(true);

        assertThatThrownBy(() -> service.modificar(2L, new UbicacionRequest("PIW-PROD", "X", TipoUbicacion.UNIDAD, 3L)))
                .isInstanceOf(ReglaNegocioException.class)
                .extracting("codigo").isEqualTo("JERARQUIA_INVALIDA");
    }

    @Test
    void eliminar_ubicacionVacia_laBorra() {
        Ubicacion unidad = unidad(3, "PIW-U100", area(2, "PIW-PROD", planta(1)));
        when(repository.findById(3L)).thenReturn(Optional.of(unidad));

        service.eliminar(3L);

        verify(repository).delete(unidad);
    }

    @Test
    void eliminar_conHijos_lanzaUbicacionConHijos() {
        when(repository.findById(1L)).thenReturn(Optional.of(planta(1)));
        when(repository.existsByPadreId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.eliminar(1L))
                .isInstanceOf(ReglaNegocioException.class)
                .extracting("codigo").isEqualTo("UBICACION_CON_HIJOS");
        verify(repository, never()).delete(any());
    }

    @Test
    void eliminar_conEquipos_lanzaUbicacionConEquipos() {
        when(repository.findById(3L)).thenReturn(Optional.of(unidad(3, "PIW-U100", area(2, "PIW-PROD", planta(1)))));
        when(repository.tieneEquipos(3L)).thenReturn(true);

        assertThatThrownBy(() -> service.eliminar(3L))
                .isInstanceOf(ReglaNegocioException.class)
                .extracting("codigo").isEqualTo("UBICACION_CON_EQUIPOS");
        verify(repository, never()).delete(any());
    }

    @Test
    void obtener_inexistente_lanzaRecursoNoEncontrado() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.obtener(42L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe ubicación con id 42");
    }
}
