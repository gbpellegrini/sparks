package com.aerialt.sparks.security;

import static com.aerialt.sparks.Autenticacion.comoRol;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.aerialt.sparks.IntegracionTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** Gestión de usuarios por el admin, y que un usuario creado así pueda loguearse de verdad. */
@IntegracionTest
@AutoConfigureMockMvc
class UsuariosIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void crearAdmin() {
        jdbc.execute("TRUNCATE usuario RESTART IDENTITY CASCADE");
        // Usuario 1 = el "sub" de los tokens de prueba
        jdbc.update("""
                INSERT INTO usuario (email, password_hash, nombre, rol)
                VALUES ('admin@planta.test', 'no-se-usa', 'Ana Admin', 'ADMIN')
                """);
    }

    @Test
    void crear_comoAdmin_elNuevoUsuarioPuedeLoguearse() throws Exception {
        mvc.perform(post("/api/usuarios").with(comoRol(Rol.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(alta("Tecnico@Planta.test", "clave-segura-1", "MANTENIMIENTO")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("tecnico@planta.test"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(content().string(not(containsString("password"))))
                .andExpect(content().string(not(containsString("clave-segura-1"))));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"tecnico@planta.test\", \"password\": \"clave-segura-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("MANTENIMIENTO"));
    }

    @ParameterizedTest
    @EnumSource(value = Rol.class, names = "ADMIN", mode = EnumSource.Mode.EXCLUDE)
    void crear_sinSerAdmin_devuelve403(Rol rol) throws Exception {
        mvc.perform(post("/api/usuarios").with(comoRol(rol))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(alta("x@planta.test", "clave-segura-1", "OPERADOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void listar_sinSerAdmin_devuelve403() throws Exception {
        mvc.perform(get("/api/usuarios").with(comoRol(Rol.SUPERVISOR)))
                .andExpect(status().isForbidden());
    }

    @Test
    void crear_emailDuplicado_devuelve409() throws Exception {
        mvc.perform(post("/api/usuarios").with(comoRol(Rol.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(alta("ADMIN@planta.test", "clave-segura-1", "OPERADOR")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EMAIL_DUPLICADO"));
    }

    @Test
    void crear_passwordCorta_devuelve400() throws Exception {
        mvc.perform(post("/api/usuarios").with(comoRol(Rol.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(alta("x@planta.test", "corta", "OPERADOR")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].campo").value("password"));
    }

    @Test
    void modificar_desactivarUsuario_yaNoPuedeLoguearse() throws Exception {
        long id = crear("operador@planta.test", "clave-segura-1", "OPERADOR");

        mvc.perform(patch("/api/usuarios/{id}", id).with(comoRol(Rol.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"operador@planta.test\", \"password\": \"clave-segura-1\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void modificar_cambiarRol_seAplica() throws Exception {
        long id = crear("operador@planta.test", "clave-segura-1", "OPERADOR");

        mvc.perform(patch("/api/usuarios/{id}", id).with(comoRol(Rol.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rol\": \"SUPERVISOR\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("SUPERVISOR"));
    }

    @Test
    void modificar_adminSeDesactivaASiMismo_devuelve409() throws Exception {
        mvc.perform(patch("/api/usuarios/{id}", 1).with(comoRol(Rol.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\": false}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("AUTO_MODIFICACION"));
    }

    @Test
    void modificar_adminSeQuitaElRol_devuelve409() throws Exception {
        mvc.perform(patch("/api/usuarios/{id}", 1).with(comoRol(Rol.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rol\": \"OPERADOR\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("AUTO_MODIFICACION"));
    }

    private long crear(String email, String password, String rol) throws Exception {
        String respuesta = mvc.perform(post("/api/usuarios").with(comoRol(Rol.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(alta(email, password, rol)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(respuesta, "$.id")).longValue();
    }

    private static String alta(String email, String password, String rol) {
        return """
                {"email": "%s", "password": "%s", "nombre": "Usuario de prueba", "rol": "%s"}
                """.formatted(email, password, rol);
    }
}
