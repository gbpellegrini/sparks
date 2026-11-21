package com.aerialt.sparks.ubicaciones;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.aerialt.sparks.common.error.RecursoNoEncontradoException;
import com.aerialt.sparks.common.error.ReglaNegocioException;
import com.aerialt.sparks.ubicaciones.dto.UbicacionArbolResponse;
import com.aerialt.sparks.ubicaciones.dto.UbicacionRequest;
import com.aerialt.sparks.ubicaciones.dto.UbicacionResponse;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de ubicaciones. Coordina repositorio y entidad; las reglas de
 * jerarquía las valida la entidad, acá van las que necesitan consultar la base.
 */
@Service
@Transactional(readOnly = true)
public class UbicacionService {

    private static final Comparator<Ubicacion> POR_CODIGO = Comparator.comparing(Ubicacion::getCodigo);

    private final UbicacionRepository repository;
    private final UbicacionMapper mapper;

    public UbicacionService(UbicacionRepository repository, UbicacionMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    /** Árbol completo. Son pocas filas: se leen todas en una consulta y se anidan en memoria. */
    public List<UbicacionArbolResponse> arbol() {
        List<Ubicacion> todas = repository.findAll();
        Map<Long, List<Ubicacion>> hijosPorPadre = todas.stream()
                .filter(u -> u.getPadre() != null)
                .collect(Collectors.groupingBy(u -> u.getPadre().getId()));
        return todas.stream()
                .filter(u -> u.getPadre() == null)
                .sorted(POR_CODIGO)
                .map(raiz -> nodo(raiz, hijosPorPadre))
                .toList();
    }

    public UbicacionResponse obtener(Long id) {
        return mapper.aResponse(buscar(id));
    }

    @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
    @Transactional
    public UbicacionResponse crear(UbicacionRequest request) {
        if (repository.existsByCodigo(request.codigo())) {
            throw codigoDuplicado(request.codigo());
        }
        Ubicacion ubicacion = Ubicacion.crear(request.codigo(), request.nombre(), request.tipo(),
                buscarPadre(request.padreId()));
        return mapper.aResponse(repository.save(ubicacion));
    }

    @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
    @Transactional
    public UbicacionResponse modificar(Long id, UbicacionRequest request) {
        Ubicacion ubicacion = buscar(id);
        if (repository.existsByCodigoAndIdNot(request.codigo(), id)) {
            throw codigoDuplicado(request.codigo());
        }
        ubicacion.modificar(request.codigo(), request.nombre(), request.tipo(),
                buscarPadre(request.padreId()), repository.existsByPadreId(id));
        return mapper.aResponse(ubicacion);
    }

    /** Solo se elimina una ubicación vacía: sin ubicaciones hijas ni equipos. */
    @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
    @Transactional
    public void eliminar(Long id) {
        Ubicacion ubicacion = buscar(id);
        if (repository.existsByPadreId(id)) {
            throw new ReglaNegocioException("UBICACION_CON_HIJOS",
                    "La ubicación %s tiene ubicaciones hijas".formatted(ubicacion.getCodigo()));
        }
        if (repository.tieneEquipos(id)) {
            throw new ReglaNegocioException("UBICACION_CON_EQUIPOS",
                    "La ubicación %s tiene equipos asignados".formatted(ubicacion.getCodigo()));
        }
        repository.delete(ubicacion);
    }

    private UbicacionArbolResponse nodo(Ubicacion ubicacion, Map<Long, List<Ubicacion>> hijosPorPadre) {
        List<UbicacionArbolResponse> hijos = hijosPorPadre.getOrDefault(ubicacion.getId(), List.of()).stream()
                .sorted(POR_CODIGO)
                .map(hijo -> nodo(hijo, hijosPorPadre))
                .toList();
        return mapper.aNodo(ubicacion, hijos);
    }

    private Ubicacion buscar(Long id) {
        return repository.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("ubicación", id));
    }

    private Ubicacion buscarPadre(Long padreId) {
        return padreId == null ? null : buscar(padreId);
    }

    private static ReglaNegocioException codigoDuplicado(String codigo) {
        return new ReglaNegocioException("CODIGO_DUPLICADO", "Ya existe una ubicación con código " + codigo);
    }
}
