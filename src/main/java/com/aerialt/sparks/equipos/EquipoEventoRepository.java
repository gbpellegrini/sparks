package com.aerialt.sparks.equipos;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipoEventoRepository extends JpaRepository<EquipoEvento, Long> {
    Page<EquipoEvento> findByEquipoIdOrderByFechaDescIdDesc(Long equipoId, Pageable pageable);
}
