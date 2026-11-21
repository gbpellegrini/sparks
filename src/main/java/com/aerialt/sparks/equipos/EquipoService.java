package com.aerialt.sparks.equipos;

import java.time.Clock;
import java.time.Instant;

import com.aerialt.sparks.common.error.RecursoNoEncontradoException;
import com.aerialt.sparks.common.error.ReglaNegocioException;
import com.aerialt.sparks.equipos.dto.CambioEstadoRequest;
import com.aerialt.sparks.equipos.dto.CrearEquipoRequest;
import com.aerialt.sparks.equipos.dto.EquipoEventoResponse;
import com.aerialt.sparks.equipos.dto.EquipoFiltro;
import com.aerialt.sparks.equipos.dto.EquipoResponse;
import com.aerialt.sparks.equipos.dto.ModificarEquipoRequest;
import com.aerialt.sparks.security.UsuarioActual;
import com.aerialt.sparks.ubicaciones.Ubicacion;
import com.aerialt.sparks.ubicaciones.UbicacionRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de equipos. Las reglas las valida la entidad; acá va lo que necesita la base
 * (tag único, buscar ubicaciones) y el registro del historial (R8).
 */
@Service
@Transactional(readOnly = true)
public class EquipoService {

    private final EquipoRepository equipos;
    private final EquipoEventoRepository eventos;
    private final UbicacionRepository ubicaciones;
    private final EquipoMapper mapper;
    private final Clock clock;
    private final UsuarioActual usuarioActual;

    public EquipoService(EquipoRepository equipos, EquipoEventoRepository eventos,
                         UbicacionRepository ubicaciones, EquipoMapper mapper, Clock clock,
                         UsuarioActual usuarioActual) {
        this.equipos = equipos;
        this.eventos = eventos;
        this.ubicaciones = ubicaciones;
        this.mapper = mapper;
        this.clock = clock;
        this.usuarioActual = usuarioActual;
    }

    // ---------- Consultas ----------

    public Page<EquipoResponse> listar(EquipoFiltro filtro, Pageable pageable) {
        return equipos.findAll(EquipoSpecifications.filtrar(filtro), pageable).map(mapper::aResponse);
    }

    public EquipoResponse obtener(Long id) {
        return mapper.aResponse(buscar(id));
    }

    public Page<EquipoEventoResponse> historial(Long id, Pageable pageable) {
        buscar(id); // 404 si el equipo no existe
        return eventos.findByEquipoIdOrderByFechaDescIdDesc(id, pageable).map(mapper::aResponse);
    }

    // ---------- Comandos ----------

    @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
    @Transactional
    public EquipoResponse crear(CrearEquipoRequest request) {
        String tag = request.tag().trim().toUpperCase();
        if (equipos.existsByTag(tag)) {
            throw new ReglaNegocioException("TAG_DUPLICADO", "Ya existe un equipo con tag " + tag);
        }
        Instant ahora = Instant.now(clock);
        Equipo equipo = Equipo.crear(tag, request.datos(), buscarUbicacion(request.ubicacionId()), ahora);
        equipos.save(equipo);
        registrar(equipo, TipoEvento.ALTA,
                "Alta del equipo en " + equipo.getUbicacion().getCodigo(), ahora);
        return mapper.aResponse(equipo);
    }

    @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
    @Transactional
    public EquipoResponse modificar(Long id, ModificarEquipoRequest request) {
        Equipo equipo = buscar(id);
        Instant ahora = Instant.now(clock);
        equipo.modificar(request.datos(), ahora);

        if (!request.ubicacionId().equals(equipo.getUbicacion().getId())) {
            String origen = equipo.getUbicacion().getCodigo();
            Ubicacion destino = buscarUbicacion(request.ubicacionId());
            equipo.trasladar(destino, ahora);
            registrar(equipo, TipoEvento.TRASLADO,
                    "Traslado de %s a %s".formatted(origen, destino.getCodigo()), ahora);
        }
        return mapper.aResponse(equipos.saveAndFlush(equipo));
    }

    @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
    @Transactional
    public EquipoResponse cambiarEstado(Long id, CambioEstadoRequest request) {
        Equipo equipo = buscar(id);
        Instant ahora = Instant.now(clock);
        EstadoEquipo anterior = equipo.getEstado();
        equipo.cambiarEstado(request.estado(), ahora);
        registrar(equipo, TipoEvento.CAMBIO_ESTADO,
                "Estado %s → %s".formatted(anterior, request.estado()), ahora);
        return mapper.aResponse(equipos.saveAndFlush(equipo));
    }

    @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
    @Transactional
    public EquipoResponse darDeBaja(Long id) {
        Equipo equipo = buscar(id);
        Instant ahora = Instant.now(clock);
        equipo.darDeBaja(ahora);
        registrar(equipo, TipoEvento.BAJA, "Baja del equipo", ahora);
        return mapper.aResponse(equipos.saveAndFlush(equipo));
    }

    // ---------- Auxiliares ----------

    private Equipo buscar(Long id) {
        return equipos.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("equipo", id));
    }

    private Ubicacion buscarUbicacion(Long id) {
        return ubicaciones.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("ubicación", id));
    }

    /** R8: cada cambio del equipo queda en el historial, en la misma transacción. */
    private void registrar(Equipo equipo, TipoEvento tipo, String descripcion, Instant fecha) {
        eventos.save(EquipoEvento.registrar(equipo, tipo, descripcion, usuarioActual.id(), fecha));
    }
}
