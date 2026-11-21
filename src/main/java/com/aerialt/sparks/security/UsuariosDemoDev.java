package com.aerialt.sparks.security;

import java.time.Clock;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Solo en el perfil dev: si no hay usuarios, crea uno por rol con contraseña demo1234
 * para poder probar la API. En producción nunca corre.
 */
@Component
@Profile("dev")
public class UsuariosDemoDev implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(UsuariosDemoDev.class);
    private static final String PASSWORD_DEMO = "demo1234";

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UsuariosDemoDev(UsuarioRepository usuarios, PasswordEncoder passwordEncoder, Clock clock) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarios.count() > 0) {
            return;
        }
        Instant ahora = Instant.now(clock);
        String hash = passwordEncoder.encode(PASSWORD_DEMO);
        for (Rol rol : Rol.values()) {
            String email = rol.name().toLowerCase() + "@planta.demo";
            String nombre = "Demo " + rol.name().charAt(0) + rol.name().substring(1).toLowerCase();
            usuarios.save(Usuario.crear(email, hash, nombre, rol, ahora));
        }
        log.info("Usuarios demo creados: <rol>@planta.demo / {}", PASSWORD_DEMO);
    }
}
