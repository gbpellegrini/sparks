package com.aerialt.sparks.security;

import com.aerialt.sparks.common.error.CredencialesInvalidasException;
import com.aerialt.sparks.security.dto.LoginRequest;
import com.aerialt.sparks.security.dto.LoginResponse;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Login: verifica credenciales y emite el token. */
@Service
@Transactional(readOnly = true)
public class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder, TokenService tokens) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
    }

    public LoginResponse login(LoginRequest request) {
        Usuario usuario = usuarios.findByEmail(request.email().trim().toLowerCase())
                .filter(Usuario::isActivo)
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(CredencialesInvalidasException::new);

        TokenEmitido token = tokens.emitir(usuario);
        return new LoginResponse(token.valor(), "Bearer", token.expira(),
                usuario.getId(), usuario.getNombre(), usuario.getRol());
    }
}