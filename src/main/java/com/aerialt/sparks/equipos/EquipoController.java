package com.aerialt.sparks.equipos;

import java.net.URI;

import com.aerialt.sparks.equipos.dto.CambioEstadoRequest;
import com.aerialt.sparks.equipos.dto.CrearEquipoRequest;
import com.aerialt.sparks.equipos.dto.EquipoEventoResponse;
import com.aerialt.sparks.equipos.dto.EquipoFiltro;
import com.aerialt.sparks.equipos.dto.EquipoResponse;
import com.aerialt.sparks.equipos.dto.ModificarEquipoRequest;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Endpoints de equipos. Solo traduce HTTP ↔ service: sin reglas de negocio. */
@RestController
@RequestMapping("/api/equipos")
public class EquipoController {

    private final EquipoService service;

    public EquipoController(EquipoService service) {
        this.service = service;
    }

    /** GET /api/equipos?tipo=BOMBA&estado=OPERATIVO&q=p-101&page=0&size=20&sort=tag */
    @GetMapping
    public Page<EquipoResponse> listar(EquipoFiltro filtro,
                                       @PageableDefault(size = 20, sort = "tag") Pageable pageable) {
        return service.listar(filtro, pageable);
    }

    @GetMapping("/{id}")
    public EquipoResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    public ResponseEntity<EquipoResponse> crear(@Valid @RequestBody CrearEquipoRequest request) {
        EquipoResponse creado = service.crear(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.id()).toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @PutMapping("/{id}")
    public EquipoResponse modificar(@PathVariable Long id, @Valid @RequestBody ModificarEquipoRequest request) {
        return service.modificar(id, request);
    }

    @PostMapping("/{id}/estado")
    public EquipoResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstadoRequest request) {
        return service.cambiarEstado(id, request);
    }

    @PostMapping("/{id}/baja")
    public EquipoResponse darDeBaja(@PathVariable Long id) {
        return service.darDeBaja(id);
    }

    @GetMapping("/{id}/historial")
    public Page<EquipoEventoResponse> historial(@PathVariable Long id,
                                                @PageableDefault(size = 20) Pageable pageable) {
        return service.historial(id, pageable);
    }
}
