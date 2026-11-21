package com.aerialt.sparks.security;

import com.aerialt.sparks.security.dto.LoginRequest;
import com.aerialt.sparks.security.dto.LoginResponse;
import com.aerialt.sparks.security.dto.UsuarioActualResponse;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Login (público) y datos del usuario autenticado. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    /** Spring ya validó el token: el Jwt llega como principal y sus claims dicen quién es. */
    @GetMapping("/me")
    public UsuarioActualResponse me(@AuthenticationPrincipal Jwt jwt) {
        return new UsuarioActualResponse(
                Long.valueOf(jwt.getSubject()),
                jwt.getClaimAsString("email"),
                jwt.getClaimAsString("nombre"),
                Rol.valueOf(jwt.getClaimAsString("rol")));
    }
}
