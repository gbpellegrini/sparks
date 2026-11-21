package com.aerialt.sparks.equipos;

import java.util.ArrayList;
import java.util.List;

import com.aerialt.sparks.equipos.dto.EquipoFiltro;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

/** Construye la consulta dinámica del listado: solo agrega las condiciones de los filtros presentes. */
final class EquipoSpecifications {

    private EquipoSpecifications() {
    }

    static Specification<Equipo> filtrar(EquipoFiltro f) {
        return (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (f.tipo() != null) {
                condiciones.add(cb.equal(root.get("tipo"), f.tipo()));
            }
            if (f.estado() != null) {
                condiciones.add(cb.equal(root.get("estado"), f.estado()));
            }
            if (f.criticidad() != null) {
                condiciones.add(cb.equal(root.get("criticidad"), f.criticidad()));
            }
            if (f.ubicacionId() != null) {
                condiciones.add(cb.equal(root.get("ubicacion").get("id"), f.ubicacionId()));
            }
            if (f.q() != null && !f.q().isBlank()) {
                String patron = "%" + f.q().trim().toLowerCase() + "%";
                condiciones.add(cb.or(
                        cb.like(cb.lower(root.get("tag")), patron),
                        cb.like(cb.lower(root.get("nombre")), patron)));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }
}
