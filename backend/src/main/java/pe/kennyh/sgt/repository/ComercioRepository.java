package pe.kennyh.sgt.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.kennyh.sgt.domain.Comercio;
import pe.kennyh.sgt.domain.Enums.EstadoComercio;

public interface ComercioRepository extends JpaRepository<Comercio, Long> {

    boolean existsByRuc(String ruc);

    @Query("""
            select c from Comercio c
            where (:estado is null or c.estado = :estado)
              and (:q is null
                   or lower(c.razonSocial) like lower(concat('%', :q, '%'))
                   or lower(c.nombreComercial) like lower(concat('%', :q, '%'))
                   or c.ruc like concat(:q, '%'))
            """)
    Page<Comercio> buscar(@Param("q") String q, @Param("estado") EstadoComercio estado, Pageable pageable);
}
