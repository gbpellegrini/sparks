package com.aerialt.sparks.ubicaciones;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
 * Ubicaciones de punta a punta por HTTP contra PostgreSQL real.
 */
@IntegracionTest
@AutoConfigureMockMvc
class UbicacionesIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void limpiarBase() {
        jdbc.execute("TRUNCATE equipo_evento, equipo, ubicacion RESTART IDENTITY CASCADE");
    }

    @Test
    void arbol_conTresNiveles_devuelveHijosAnidados() throws Exception {
        long planta = crear("PIW", "Planta Ingeniero White", "PLANTA", null);
        long produccion = crear("PIW-PROD", "Producción", "AREA", planta);
        crear("PIW-TANQ", "Tanques", "AREA", planta);
        crear("PIW-U100", "U-100 Etileno", "UNIDAD", produccion);
        crear("PIW-U200", "U-200 Polietileno", "UNIDAD", produccion);

        mvc.perform(get("/api/ubicaciones").with(supervisor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codigo").value("PIW"))
                .andExpect(jsonPath("$[0].hijos[*].codigo").value(org.hamcrest.Matchers.contains("PIW-PROD", "PIW-TANQ")))
                .andExpect(jsonPath("$[0].hijos[0].hijos[*].codigo").value(org.hamcrest.Matchers.contains("PIW-U100", "PIW-U200")))
                .andExpect(jsonPath("$[0].hijos[1].hijos").isEmpty());
    }

    @Test
    void crear_codigoDuplicado_devuelve409() throws Exception {
        crear("PIW", "Planta", "PLANTA", null);

        mvc.perform(post("/api/ubicaciones").with(supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content(json("PIW", "Otra", "PLANTA", null)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CODIGO_DUPLICADO"));
    }

    @Test
    void crear_unidadBajoPlanta_devuelve409JerarquiaInvalida() throws Exception {
        long planta = crear("PIW", "Planta", "PLANTA", null);

        mvc.perform(post("/api/ubicaciones").with(supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content(json("PIW-U100", "U-100", "UNIDAD", planta)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("JERARQUIA_INVALIDA"));
    }

    @Test
    void modificar_moverUnidadDeArea_persisteElNuevoPadre() throws Exception {
        long planta = crear("PIW", "Planta", "PLANTA", null);
        long produccion = crear("PIW-PROD", "Producción", "AREA", planta);
        long servicios = crear("PIW-SERV", "Servicios Auxiliares", "AREA", planta);
        long unidad = crear("PIW-U300", "U-300 Agua de enfriamiento", "UNIDAD", produccion);

        mvc.perform(put("/api/ubicaciones/{id}", unidad).with(supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content(json("PIW-U300", "U-300 Agua de enfriamiento", "UNIDAD", servicios)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.padreId").value(servicios));

        mvc.perform(get("/api/ubicaciones/{id}", unidad).with(supervisor()))
                .andExpect(jsonPath("$.padreId").value(servicios));
    }

    @Test
    void eliminar_hoja_devuelve204YDesaparece() throws Exception {
        long planta = crear("PIW", "Planta", "PLANTA", null);

        mvc.perform(delete("/api/ubicaciones/{id}", planta).with(supervisor())).andExpect(status().isNoContent());
        mvc.perform(get("/api/ubicaciones/{id}", planta).with(supervisor())).andExpect(status().isNotFound());
    }

    @Test
    void eliminar_conHijos_devuelve409() throws Exception {
        long planta = crear("PIW", "Planta", "PLANTA", null);
        crear("PIW-PROD", "Producción", "AREA", planta);

        mvc.perform(delete("/api/ubicaciones/{id}", planta).with(supervisor()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("UBICACION_CON_HIJOS"));
    }

    @Test
    void eliminar_conEquipos_devuelve409() throws Exception {
        long planta = crear("PIW", "Planta", "PLANTA", null);
        // Insert directo: el paquete equipos todavía no existe y este test no debe depender de él
        jdbc.update("""
                INSERT INTO equipo (tag, nombre, tipo, criticidad, estado, ubicacion_id)
                VALUES ('P-101A', 'Bomba de carga', 'BOMBA', 'A', 'OPERATIVO', ?)
                """, planta);

        mvc.perform(delete("/api/ubicaciones/{id}", planta).with(supervisor()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("UBICACION_CON_EQUIPOS"));
    }

    private long crear(String codigo, String nombre, String tipo, Long padreId) throws Exception {
        String respuesta = mvc.perform(post("/api/ubicaciones").with(supervisor()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(codigo, nombre, tipo, padreId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(respuesta, "$.id")).longValue();
    }

    private static String json(String codigo, String nombre, String tipo, Long padreId) {
        return """
                {"codigo": "%s", "nombre": "%s", "tipo": "%s", "padreId": %s}
                """.formatted(codigo, nombre, tipo, padreId);
    }
}
