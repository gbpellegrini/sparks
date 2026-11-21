package com.aerialt.sparks.equipos;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface EquipoRepository extends JpaRepository<Equipo, Long>, JpaSpecificationExecutor<Equipo> {

    boolean existsByTag(String tag);

    /** Listado filtrado. Trae la ubicación en el mismo JOIN para evitar el problema N+1. */
    @Override
    @EntityGraph(attributePaths = "ubicacion")
    Page<Equipo> findAll(Specification<Equipo> spec, Pageable pageable);
}
