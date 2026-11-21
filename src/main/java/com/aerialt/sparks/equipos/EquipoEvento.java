package com.aerialt.sparks.equipos;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Una línea del historial de un equipo. Es inmutable: se registra una vez y nunca se modifica,
 * por eso no tiene @Version, updatedAt ni métodos que cambien su estado.
 */
@Entity
@Table(name = "equipo_evento")
public class EquipoEvento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipo_id", nullable = false, updatable = false)
    private Equipo equipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    private TipoEvento tipo;

    @Column(nullable = false, length = 500, updatable = false)
    private String descripcion;

    /** Quién lo provocó; null si lo generó un job. Pasa a ser relación con Usuario en la etapa 2. */
    @Column(updatable = false)
    private Long usuarioId;

    /** Entidad relacionada (ORDEN_TRABAJO, INSPECCION...), si la hay. */
    @Column(length = 30, updatable = false)
    private String refTipo;

    @Column(updatable = false)
    private Long refId;

    @Column(nullable = false, updatable = false)
    private Instant fecha;

    /** Requerido por JPA. */
    protected EquipoEvento() {
    }

    /** Registra un evento sin entidad relacionada (alta, traslado, cambio de estado, baja). */
    public static EquipoEvento registrar(Equipo equipo, TipoEvento tipo, String descripcion,
                                         Long usuarioId, Instant fecha) {
        return registrar(equipo, tipo, descripcion, usuarioId, null, null, fecha);
    }

    /** Registra un evento que apunta a otra entidad (por ejemplo una OT o una inspección). */
    public static EquipoEvento registrar(Equipo equipo, TipoEvento tipo, String descripcion,
                                         Long usuarioId, String refTipo, Long refId, Instant fecha) {
        EquipoEvento evento = new EquipoEvento();
        evento.equipo = equipo;
        evento.tipo = tipo;
        evento.descripcion = descripcion;
        evento.usuarioId = usuarioId;
        evento.refTipo = refTipo;
        evento.refId = refId;
        evento.fecha = fecha;
        return evento;
    }

    public Long getId() { return id; }
    public Equipo getEquipo() { return equipo; }
    public TipoEvento getTipo() { return tipo; }
    public String getDescripcion() { return descripcion; }
    public Long getUsuarioId() { return usuarioId; }
    public String getRefTipo() { return refTipo; }
    public Long getRefId() { return refId; }
    public Instant getFecha() { return fecha; }
}
