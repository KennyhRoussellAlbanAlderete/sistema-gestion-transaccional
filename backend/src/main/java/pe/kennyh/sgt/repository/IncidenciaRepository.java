package pe.kennyh.sgt.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.kennyh.sgt.domain.Enums.EstadoIncidencia;
import pe.kennyh.sgt.domain.Enums.PrioridadIncidencia;
import pe.kennyh.sgt.domain.Incidencia;

import java.util.Collection;

public interface IncidenciaRepository extends JpaRepository<Incidencia, Long> {

    @EntityGraph(attributePaths = {"comercio", "transaccion"})
    @Query("""
            select i from Incidencia i
            where (:estado is null or i.estado = :estado)
              and (:prioridad is null or i.prioridad = :prioridad)
              and (:comercioId is null or i.comercio.id = :comercioId)
            """)
    Page<Incidencia> buscar(@Param("estado") EstadoIncidencia estado,
                            @Param("prioridad") PrioridadIncidencia prioridad,
                            @Param("comercioId") Long comercioId,
                            Pageable pageable);

    long countByEstadoIn(Collection<EstadoIncidencia> estados);
}
