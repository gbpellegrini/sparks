package com.aerialt.sparks.ubicaciones;

import com.aerialt.sparks.common.error.ReglaNegocioException;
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
 * Lugar físico de la planta. Forma un árbol: PLANTA → AREA → UNIDAD.
 * La regla de jerarquía vive acá: no hay forma de construir o modificar
 * una ubicación con un padre inválido.
 */
@Entity
@Table(name = "ubicacion")
public class Ubicacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String codigo;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoUbicacion tipo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "padre_id")
    private Ubicacion padre;

    /** Requerido por JPA. */
    protected Ubicacion() {
    }

    private Ubicacion(String codigo, String nombre, TipoUbicacion tipo, Ubicacion padre) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.tipo = tipo;
        this.padre = padre;
    }

    /** Crea una ubicación validando que el padre corresponda al nivel. */
    public static Ubicacion crear(String codigo, String nombre, TipoUbicacion tipo, Ubicacion padre) {
        validarJerarquia(tipo, padre);
        return new Ubicacion(codigo, nombre, tipo, padre);
    }

    /**
     * Modifica todos los datos. Si la ubicación tiene hijos no puede cambiar de tipo,
     * porque los hijos quedarían colgando de un nivel equivocado.
     */
    public void modificar(String codigo, String nombre, TipoUbicacion tipo, Ubicacion padre, boolean tieneHijos) {
        if (tieneHijos && tipo != this.tipo) {
            throw new ReglaNegocioException("JERARQUIA_INVALIDA",
                    "La ubicación %s tiene ubicaciones hijas: no puede pasar de %s a %s"
                            .formatted(this.codigo, this.tipo, tipo));
        }
        validarJerarquia(tipo, padre);
        this.codigo = codigo;
        this.nombre = nombre;
        this.tipo = tipo;
        this.padre = padre;
    }

    private static void validarJerarquia(TipoUbicacion tipo, Ubicacion padre) {
        TipoUbicacion requerido = tipo.tipoPadreRequerido();
        if (requerido == null && padre != null) {
            throw new ReglaNegocioException("JERARQUIA_INVALIDA",
                    "Una ubicación de tipo %s no puede tener padre".formatted(tipo));
        }
        if (requerido != null && (padre == null || padre.getTipo() != requerido)) {
            throw new ReglaNegocioException("JERARQUIA_INVALIDA",
                    "Una ubicación de tipo %s debe colgar de una de tipo %s".formatted(tipo, requerido));
        }
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public TipoUbicacion getTipo() {
        return tipo;
    }

    public Ubicacion getPadre() {
        return padre;
    }
}
