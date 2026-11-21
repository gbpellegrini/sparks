package com.aerialt.sparks.security;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import com.aerialt.sparks.common.error.RecursoNoEncontradoException;
import com.aerialt.sparks.common.error.ReglaNegocioException;
import com.aerialt.sparks.security.dto.CrearUsuarioRequest;
import com.aerialt.sparks.security.dto.ModificarUsuarioRequest;
import com.aerialt.sparks.security.dto.UsuarioResponse;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Gestión de usuarios. Todo el service es exclusivo del rol ADMIN. */
@Service
@Transactional(readOnly = true)
@PreAuthorize("hasRole('ADMIN')")
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final UsuarioMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioActual usuarioActual;
    private final Clock clock;

    public UsuarioService(UsuarioRepository usuarios, UsuarioMapper mapper, PasswordEncoder passwordEncoder,
                          UsuarioActual usuarioActual, Clock clock) {
        this.usuarios = usuarios;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
        this.usuarioActual = usuarioActual;
        this.clock = clock;
    }

    public Page<UsuarioResponse> listar(Pageable pageable) {
        return usuarios.findAll(pageable).map(mapper::aResponse);
    }

    public UsuarioResponse obtener(Long id) {
        return mapper.aResponse(buscar(id));
    }

    @Transactional
    public UsuarioResponse crear(CrearUsuarioRequest request) {
        String email = request.email().trim().toLowerCase();
        if (usuarios.existsByEmail(email)) {
            throw new ReglaNegocioException("EMAIL_DUPLICADO", "Ya existe un usuario con email " + email);
        }
        Usuario usuario = Usuario.crear(email, passwordEncoder.encode(request.password()),
                request.nombre(), request.rol(), Instant.now(clock));
        return mapper.aResponse(usuarios.save(usuario));
    }

    /**
     * Cambia el rol y/o el estado. Un admin no puede quitarse el rol ni desactivarse a sí mismo:
     * evita que el sistema quede sin nadie que pueda administrarlo.
     */
    @Transactional
    public UsuarioResponse modificar(Long id, ModificarUsuarioRequest request) {
        Usuario usuario = buscar(id);
        boolean esElMismo = Objects.equals(id, usuarioActual.id());

        if (request.rol() != null && request.rol() != usuario.getRol()) {
            if (esElMismo) {
                throw autoModificacion("cambiar tu propio rol");
            }
            usuario.cambiarRol(request.rol());
        }
        if (request.activo() != null && request.activo() != usuario.isActivo()) {
            if (request.activo()) {
                usuario.activar();
            } else {
                if (esElMismo) {
                    throw autoModificacion("desactivar tu propio usuario");
                }
                usuario.desactivar();
            }
        }
        return mapper.aResponse(usuario);
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("usuario", id));
    }

    private static ReglaNegocioException autoModificacion(String accion) {
        return new ReglaNegocioException("AUTO_MODIFICACION", "No podés " + accion);
    }
}
