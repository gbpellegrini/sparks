package com.aerialt.sparks.equipos;

import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.aerialt.sparks.common.error.ReglaNegocioException;
import com.aerialt.sparks.ubicaciones.TipoUbicacion;
import com.aerialt.sparks.ubicaciones.Ubicacion;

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
import jakarta.persistence.Version;

@Entity
@Table(name = "equipo")
public class Equipo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String tag;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoEquipo tipo;

    @Column(length = 80)
    private String fabricante;

    @Column(length = 80)
    private String modelo;

    @Column(length = 80)
    private String nroSerie;               // columna nro_serie (Spring convierte el nombre)

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, length = 1)
    private Criticidad criticidad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoEquipo estado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ubicacion_id", nullable = false)
    private Ubicacion ubicacion;

    private LocalDate fechaInstalacion;

    @Version
    private Long version;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    /** Requerido por JPA. */
    protected Equipo() {
    }

      /** Da de alta un equipo. Siempre arranca OPERATIVO y en una UNIDAD. */
    public static Equipo crear(String tag, DatosEquipo datos, Ubicacion ubicacion, Instant ahora) {
        validarUbicacion(ubicacion);
        Equipo equipo = new Equipo();
        equipo.tag = tag.trim().toUpperCase();
        equipo.aplicarDatos(datos);
        equipo.ubicacion = ubicacion;
        equipo.estado = EstadoEquipo.OPERATIVO;
        equipo.createdAt = ahora;
        equipo.updatedAt = ahora;
        return equipo;
    }

    public void modificar(DatosEquipo datos, Instant ahora) {
        validarNoDadoDeBaja();
        aplicarDatos(datos);
        this.updatedAt = ahora;
    }

    public void trasladar(Ubicacion nueva, Instant ahora) {
        validarNoDadoDeBaja();
        validarUbicacion(nueva);

        if(nueva.getId().equals(this.ubicacion.getId())) {
            throw new ReglaNegocioException("TRASLADO_INVALIDO", "El equipo %s ya esta en %s".formatted(tag, nueva.getCodigo()));
        }

        this.ubicacion = nueva;
        this.updatedAt = ahora;
    }

    public void cambiarEstado(EstadoEquipo nuevo, Instant ahora) {
        validarNoDadoDeBaja();

        if (nuevo == EstadoEquipo.BAJA || nuevo == EstadoEquipo.EN_MANTENIMIENTO) {
            throw new ReglaNegocioException("CAMBIO_ESTADO_INVALIDO",
                    "El estado %s no se asigna manualmente".formatted(nuevo));
        }

        if (nuevo == this.estado) {
            throw new ReglaNegocioException("CAMBIO_ESTADO_INVALIDO",
                    "El equipo %s ya está %s".formatted(tag, nuevo));
        }

        this.estado = nuevo;
        this.updatedAt = ahora;
    }

    public void darDeBaja(Instant ahora) {
        // TODO etapa 3: validar que no tenga órdenes de trabajo abiertas (R6)
        validarNoDadoDeBaja();

        this.estado = EstadoEquipo.BAJA;
        this.updatedAt = ahora;
    }

    public boolean estaDadoDeBaja() {
        return estado == EstadoEquipo.BAJA;
    }

    private void aplicarDatos(DatosEquipo datos) {
        this.nombre = datos.nombre();
        this.tipo = datos.tipo();
        this.fabricante = datos.fabricante();
        this.modelo = datos.modelo();
        this.nroSerie = datos.nroSerie();
        this.criticidad = datos.criticidad();
        this.fechaInstalacion = datos.fechaInstalacion();
    }

    private void validarNoDadoDeBaja() {
        if (estaDadoDeBaja()) {
            throw new ReglaNegocioException("EQUIPO_DADO_DE_BAJA",
                    "El equipo %s está dado de baja y no admite cambios".formatted(tag));
        }
    }

    private static void validarUbicacion(Ubicacion ubicacion) {
        if (ubicacion.getTipo() != TipoUbicacion.UNIDAD) {
                    throw new ReglaNegocioException("UBICACION_INVALIDA",
                            "Un equipo solo puede ubicarse en una UNIDAD, no en %s".formatted(ubicacion.getTipo()));
                }
    }

    //Getters
    public Long getId() { return id; }
    public String getTag() { return tag; }
    public String getNombre() { return nombre; }
    public TipoEquipo getTipo() { return tipo; }
    public String getFabricante() { return fabricante; }
    public String getModelo() { return modelo; }
    public String getNroSerie() { return nroSerie; }
    public Criticidad getCriticidad() { return criticidad; }
    public EstadoEquipo getEstado() { return estado; }
    public Ubicacion getUbicacion() { return ubicacion; }
    public LocalDate getFechaInstalacion() { return fechaInstalacion; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    
}
