package com.aerialt.sparks.common.error;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Fija el formato de error (ProblemDetail) usando un controller que existe solo en este test.
 */
@WebMvcTest(controllers = ManejadorGlobalErroresTest.ControllerDePrueba.class)
@AutoConfigureMockMvc(addFilters = false) // seguridad fuera: acá se prueba solo la capa HTTP
@Import(ManejadorGlobalErroresTest.ControllerDePrueba.class)
class ManejadorGlobalErroresTest {

    @Autowired
    MockMvc mvc;

    @Test
    void recursoNoEncontrado_devuelve404ConProblemDetail() throws Exception {
        mvc.perform(get("/prueba/no-encontrado"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://sparks.local/errores/recurso-no-encontrado"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("No existe equipo con id 99"))
                .andExpect(jsonPath("$.codigo").value("RECURSO_NO_ENCONTRADO"));
    }

    @Test
    void reglaNegocio_devuelve409ConCodigoDeLaRegla() throws Exception {
        mvc.perform(get("/prueba/regla"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("https://sparks.local/errores/regla-negocio"))
                .andExpect(jsonPath("$.title").value("Regla de negocio violada"))
                .andExpect(jsonPath("$.codigo").value("R1_PERMISO_REQUERIDO"));
    }

    @Test
    void transicionInvalida_devuelve409() throws Exception {
        mvc.perform(get("/prueba/transicion"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("https://sparks.local/errores/transicion-invalida"))
                .andExpect(jsonPath("$.codigo").value("TRANSICION_INVALIDA"));
    }

    @Test
    void conflictoDeVersion_devuelve409() throws Exception {
        mvc.perform(get("/prueba/version"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CONFLICTO_VERSION"));
    }

    @Test
    void violacionDeIntegridad_devuelve409() throws Exception {
        mvc.perform(get("/prueba/integridad"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CONFLICTO_DATOS"));
    }

    @Test
    void validacion_devuelve400ConListaDeCampos() throws Exception {
        mvc.perform(post("/prueba/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\": \"\", \"horas\": -1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://sparks.local/errores/validacion"))
                .andExpect(jsonPath("$.codigo").value("VALIDACION"))
                .andExpect(jsonPath("$.errors[*].campo", containsInAnyOrder("nombre", "horas")));
    }

    @RestController
    static class ControllerDePrueba {

        record PedidoPrueba(@NotBlank String nombre, @Positive int horas) {
        }

        @GetMapping("/prueba/no-encontrado")
        void noEncontrado() {
            throw new RecursoNoEncontradoException("equipo", 99);
        }

        @GetMapping("/prueba/regla")
        void regla() {
            throw new ReglaNegocioException("R1_PERMISO_REQUERIDO",
                    "La OT-2026-00045 requiere un permiso de trabajo ACTIVO para iniciar");
        }

        @GetMapping("/prueba/transicion")
        void transicion() {
            throw new TransicionInvalidaException("No se puede iniciar una OT en estado ABIERTA");
        }

        @GetMapping("/prueba/version")
        void version() {
            throw new ObjectOptimisticLockingFailureException("OrdenTrabajo", 1L);
        }

        @GetMapping("/prueba/integridad")
        void integridad() {
            throw new DataIntegrityViolationException("duplicate key value violates unique constraint");
        }

        @PostMapping("/prueba/validar")
        void validar(@Valid @RequestBody PedidoPrueba pedido) {
        }
    }
}
