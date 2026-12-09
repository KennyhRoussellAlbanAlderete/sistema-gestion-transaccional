package pe.kennyh.sgt.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.kennyh.sgt.domain.Terminal;

import java.util.List;

public interface TerminalRepository extends JpaRepository<Terminal, Long> {

    List<Terminal> findByComercioIdOrderByCodigo(Long comercioId);
}
