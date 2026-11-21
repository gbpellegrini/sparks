package com.aerialt.sparks.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import com.aerialt.sparks.IntegracionTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Login real y validación real del token: acá no se usa el atajo de Autenticacion,
 * el token lo emite el login y lo valida el JwtDecoder de SecurityConfig.
 */
@IntegracionTest
@AutoConfigureMockMvc
class AuthIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    UsuarioRepository usuarios;

    @Autowired
    PasswordEncoder passwordEncoder;

    @BeforeEach
    void crearUsuarios() {
        jdbc.execute("TRUNCATE usuario RESTART IDENTITY CASCADE");
        String hash = passwordEncoder.encode("secreta123");
        Instant ahora = Instant.parse("2026-03-01T00:00:00Z");
        usuarios.save(Usuario.crear("supervisor@planta.test", hash, "Sofía Supervisora", Rol.SUPERVISOR, ahora));
        Usuario inactivo = Usuario.crear("baja@planta.test", hash, "Usuario Inactivo", Rol.OPERADOR, ahora);
        inactivo.desactivar();
        usuarios.save(inactivo);
    }

    @Test
    void login_credencialesValidas_devuelveTokenQueSirveParaLlamarALaApi() throws Exception {
        String respuesta = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("Supervisor@planta.test", "secreta123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.rol").value("SUPERVISOR"))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(respuesta, "$.token");

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("supervisor@planta.test"))
                .andExpect(jsonPath("$.rol").value("SUPERVISOR"));

        mvc.perform(get("/api/equipos").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void login_passwordIncorrecta_devuelve401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("supervisor@planta.test", "otra")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("CREDENCIALES_INVALIDAS"));
    }

    @Test
    void login_emailInexistente_devuelveElMismo401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("nadie@planta.test", "secreta123")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("CREDENCIALES_INVALIDAS"));
    }

    @Test
    void login_usuarioInactivo_devuelve401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("baja@planta.test", "secreta123")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void api_sinToken_devuelve401() throws Exception {
        mvc.perform(get("/api/equipos")).andExpect(status().isUnauthorized());
    }

    @Test
    void api_conTokenAdulterado_devuelve401() throws Exception {
        mvc.perform(get("/api/equipos").header("Authorization", "Bearer esto.no.es-un-token"))
                .andExpect(status().isUnauthorized());
    }

    private static String login(String email, String password) {
        return """
                {"email": "%s", "password": "%s"}
                """.formatted(email, password);
    }
}
