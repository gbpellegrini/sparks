package com.aerialt.sparks.ubicaciones;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.aerialt.sparks.common.error.RecursoNoEncontradoException;
import com.aerialt.sparks.ubicaciones.dto.UbicacionResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Capa HTTP de ubicaciones: códigos de estado, validación y forma de las respuestas.
 */
@WebMvcTest(UbicacionController.class)
@AutoConfigureMockMvc(addFilters = false) // seguridad fuera: acá se prueba solo la capa HTTP
class UbicacionControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    UbicacionService service;

    @Test
    void crear_valido_devuelve201ConLocation() throws Exception {
        when(service.crear(any())).thenReturn(new UbicacionResponse(7L, "PIW-PROD", "Producción", TipoUbicacion.AREA, 1L));

        mvc.perform(post("/api/ubicaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo": "PIW-PROD", "nombre": "Producción", "tipo": "AREA", "padreId": 1}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/ubicaciones/7")))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.padreId").value(1));
    }

    @Test
    void crear_camposInvalidos_devuelve400ConCadaCampo() throws Exception {
        mvc.perform(post("/api/ubicaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo": "piw prod", "nombre": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"))
                .andExpect(jsonPath("$.errors[*].campo", containsInAnyOrder("codigo", "nombre", "tipo")));
        verify(service, never()).crear(any());
    }

    @Test
    void obtener_inexistente_devuelve404() throws Exception {
        when(service.obtener(42L)).thenThrow(new RecursoNoEncontradoException("ubicación", 42L));

        mvc.perform(get("/api/ubicaciones/42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NO_ENCONTRADO"));
    }

    @Test
    void eliminar_devuelve204() throws Exception {
        mvc.perform(delete("/api/ubicaciones/3"))
                .andExpect(status().isNoContent());
        verify(service).eliminar(3L);
    }
}
