package com.aerialt.sparks.security;

import java.time.Instant;

import com.aerialt.sparks.common.error.ReglaNegocioException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Usuario del sistema. Guarda solo el hash de la contraseña (BCrypt), nunca la contraseña en texto plano.
 */
@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    @Column(nullable = false)
    private boolean activo;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    /** Requerido por JPA. */
    protected Usuario() {
    }

    /** Crea un usuario activo. Recibe el hash ya calculado: la entidad no conoce el algoritmo. */
    public static Usuario crear(String email, String passwordHash, String nombre, Rol rol, Instant ahora) {
        Usuario usuario = new Usuario();
        usuario.email = email.trim().toLowerCase();
        usuario.passwordHash = passwordHash;
        usuario.nombre = nombre;
        usuario.rol = rol;
        usuario.activo = true;
        usuario.createdAt = ahora;
        return usuario;
    }

    public void cambiarRol(Rol nuevo) {
        this.rol = nuevo;
    }

    public void cambiarPassword(String nuevoHash) {
        this.passwordHash = nuevoHash;
    }

    public void desactivar() {
        if (!activo) {
            throw new ReglaNegocioException("USUARIO_INACTIVO", "El usuario %s ya está inactivo".formatted(email));
        }
        this.activo = false;
    }

    public void activar() {
        this.activo = true;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getNombre() { return nombre; }
    public Rol getRol() { return rol; }
    public boolean isActivo() { return activo; }
    public Instant getCreatedAt() { return createdAt; }
}
