package com.aerialt.sparks.ubicaciones;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UbicacionRepository extends JpaRepository<Ubicacion, Long> {

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);

    boolean existsByPadreId(Long padreId);

    /**
     * Consulta la tabla equipo por SQL para no depender del paquete equipos:
     * ubicaciones es la base de la jerarquía y no conoce a quienes la usan.
     */
    @Query(value = "SELECT EXISTS (SELECT 1 FROM equipo WHERE ubicacion_id = :id)", nativeQuery = true)
    boolean tieneEquipos(@Param("id") Long id);
}
