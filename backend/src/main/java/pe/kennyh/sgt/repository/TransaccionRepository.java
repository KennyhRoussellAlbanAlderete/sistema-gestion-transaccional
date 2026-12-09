package pe.kennyh.sgt.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.kennyh.sgt.domain.Enums.TipoTransaccion;
import pe.kennyh.sgt.domain.Transaccion;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TransaccionRepository extends JpaRepository<Transaccion, Long>, JpaSpecificationExecutor<Transaccion> {

    @Override
    @EntityGraph(attributePaths = {"comercio", "terminal"})
    Page<Transaccion> findAll(Specification<Transaccion> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"comercio", "terminal", "transaccionOrigen"})
    Optional<Transaccion> findWithDetalleById(Long id);

    boolean existsByTransaccionOrigenIdAndTipo(Long origenId, TipoTransaccion tipo);

    @EntityGraph(attributePaths = {"comercio", "transaccionOrigen"})
    @Query("select t from Transaccion t where t.fechaHora >= :desde and t.fechaHora < :hasta")
    List<Transaccion> findEnRango(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
