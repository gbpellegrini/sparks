package com.aerialt.sparks.equipos;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static com.aerialt.sparks.Autenticacion.supervisor;

import com.aerialt.sparks.IntegracionTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Equipos de punta a punta por HTTP contra PostgreSQL real:
 * alta, filtros, cambio de estado, traslado, baja e historial (R6 y R8).
 */
@IntegracionTest
@AutoConfigureMockMvc
class EquiposIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    long u100;
    long u200;
    long area;

    @BeforeEach
    void prepararUbicaciones() throws Exception {
        jdbc.execute("TRUNCATE equipo_evento, equipo, ubicacion RESTART IDENTITY CASCADE");
        long planta = crearUbicacion("PIW", "PLANTA", null);
        area = crearUbicacion("PIW-PROD", "AREA", planta);
        u100 = crearUbicacion("PIW-U100", "UNIDAD", area);
        u200 = crearUbicacion("PIW-U200", "UNIDAD", area);
    }

    @Test
    void cicloDeVida_completo_quedaRegistradoEnElHistorial() throws Exception {
        // Alta: 201 con Location y estado OPERATIVO
        String respuesta = mvc.perform(post("/api/equipos").with(supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content(alta("P-101A", "BOMBA", u100)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/equipos/1")))
                .andExpect(jsonPath("$.estado").value("OPERATIVO"))
                .andExpect(jsonPath("$.ubicacionCodigo").value("PIW-U100"))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(respuesta, "$.id")).longValue();

        // Cambio de estado
        mvc.perform(post("/api/equipos/{id}/estado", id).with(supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\": \"FUERA_DE_SERVICIO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("FUERA_DE_SERVICIO"));

        // Traslado vía PUT con otra ubicación
        mvc.perform(put("/api/equipos/{id}", id).with(supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content(modificacion("Bomba de alimentación", u200)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ubicacionCodigo").value("PIW-U200"));

        // Baja
        mvc.perform(post("/api/equipos/{id}/baja", id).with(supervisor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("BAJA"));

        // R6: un equipo dado de baja no admite cambios
        mvc.perform(post("/api/equipos/{id}/estado", id).with(supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\": \"OPERATIVO\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EQUIPO_DADO_DE_BAJA"));

        // R8: el historial tiene todos los eventos, del más reciente al más viejo
        mvc.perform(get("/api/equipos/{id}/historial", id).with(supervisor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].tipo").value(contains("BAJA", "TRASLADO", "CAMBIO_ESTADO", "ALTA")))
                .andExpect(jsonPath("$.page.totalElements").value(4));
    }

    @Test
    void crear_tagDuplicado_devuelve409() throws Exception {
        crearEquipo("P-101A", "BOMBA", u100);

        mvc.perform(post("/api/equipos").with(supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content(alta("p-101a", "BOMBA", u100)))
                .andExpect(status().isBadRequest()); // minúsculas: no pasa la validación de formato

        mvc.perform(post("/api/equipos").with(supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content(alta("P-101A", "BOMBA", u200)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("TAG_DUPLICADO"));
    }

    @Test
    void crear_conDatosInvalidos_devuelve400ConLosCampos() throws Exception {
        mvc.perform(post("/api/equipos").with(supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tag\": \"bomba1\", \"nombre\": \"\", \"tipo\": \"BOMBA\", \"ubicacionId\": " + u100 + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"))
                .andExpect(jsonPath("$.errors[*].campo").value(
                        org.hamcrest.Matchers.containsInAnyOrder("tag", "nombre", "criticidad")));
    }

    @Test
    void crear_enUnArea_devuelve409UbicacionInvalida() throws Exception {
        mvc.perform(post("/api/equipos").with(supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content(alta("P-101A", "BOMBA", area)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("UBICACION_INVALIDA"));
    }

    @Test
    void listar_conFiltros_devuelveSoloLosQueCoinciden() throws Exception {
        crearEquipo("P-101A", "BOMBA", u100);
        crearEquipo("P-102", "BOMBA", u200);
        crearEquipo("K-201", "COMPRESOR", u100);

        mvc.perform(get("/api/equipos").with(supervisor()).param("tipo", "BOMBA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].tag").value(contains("P-101A", "P-102")))
                .andExpect(jsonPath("$.page.totalElements").value(2));

        mvc.perform(get("/api/equipos").with(supervisor()).param("ubicacionId", String.valueOf(u100)))
                .andExpect(jsonPath("$.content[*].tag").value(contains("K-201", "P-101A")));

        mvc.perform(get("/api/equipos").with(supervisor()).param("q", "k-2"))
                .andExpect(jsonPath("$.content[*].tag").value(contains("K-201")));
    }

    @Test
    void historial_deEquipoInexistente_devuelve404() throws Exception {
        mvc.perform(get("/api/equipos/{id}/historial", 999).with(supervisor()))
                .andExpect(status().isNotFound());
    }

    // ---------- Auxiliares ----------

    private long crearUbicacion(String codigo, String tipo, Long padreId) throws Exception {
        String json = """
                {"codigo": "%s", "nombre": "%s", "tipo": "%s", "padreId": %s}
                """.formatted(codigo, codigo, tipo, padreId);
        String respuesta = mvc.perform(post("/api/ubicaciones").with(supervisor()).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(respuesta, "$.id")).longValue();
    }

    private long crearEquipo(String tag, String tipo, long ubicacionId) throws Exception {
        String respuesta = mvc.perform(post("/api/equipos").with(supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content(alta(tag, tipo, ubicacionId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(respuesta, "$.id")).longValue();
    }

    private static String alta(String tag, String tipo, long ubicacionId) {
        return """
                {"tag": "%s", "nombre": "Equipo %s", "tipo": "%s", "criticidad": "A", "ubicacionId": %d}
                """.formatted(tag, tag, tipo, ubicacionId);
    }

    private static String modificacion(String nombre, long ubicacionId) {
        return """
                {"nombre": "%s", "tipo": "BOMBA", "criticidad": "A", "ubicacionId": %d}
                """.formatted(nombre, ubicacionId);
    }
}
