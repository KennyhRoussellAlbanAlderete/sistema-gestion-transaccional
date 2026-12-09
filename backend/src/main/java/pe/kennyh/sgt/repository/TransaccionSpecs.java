package pe.kennyh.sgt.repository;

import org.springframework.data.jpa.domain.Specification;
import pe.kennyh.sgt.domain.Enums.EstadoTransaccion;
import pe.kennyh.sgt.domain.Enums.MarcaTarjeta;
import pe.kennyh.sgt.domain.Enums.TipoTransaccion;
import pe.kennyh.sgt.domain.Transaccion;

import java.time.LocalDate;

/**
 * Filtros dinámicos para la búsqueda de transacciones. Todos los valores viajan como
 * parámetros enlazados (bind parameters), lo que evita inyección SQL.
 */
public final class TransaccionSpecs {

    private TransaccionSpecs() {
    }

    public static Specification<Transaccion> comercio(Long comercioId) {
        return (root, q, cb) -> comercioId == null ? null : cb.equal(root.get("comercio").get("id"), comercioId);
    }

    public static Specification<Transaccion> estado(EstadoTransaccion estado) {
        return (root, q, cb) -> estado == null ? null : cb.equal(root.get("estado"), estado);
    }

    public static Specification<Transaccion> marca(MarcaTarjeta marca) {
        return (root, q, cb) -> marca == null ? null : cb.equal(root.get("marca"), marca);
    }

    public static Specification<Transaccion> tipo(TipoTransaccion tipo) {
        return (root, q, cb) -> tipo == null ? null : cb.equal(root.get("tipo"), tipo);
    }

    public static Specification<Transaccion> referencia(String referencia) {
        return (root, q, cb) -> referencia == null || referencia.isBlank()
                ? null : cb.like(root.get("referencia"), referencia.trim() + "%");
    }

    public static Specification<Transaccion> desde(LocalDate desde) {
        return (root, q, cb) -> desde == null ? null
                : cb.greaterThanOrEqualTo(root.get("fechaHora"), desde.atStartOfDay());
    }

    public static Specification<Transaccion> hasta(LocalDate hasta) {
        return (root, q, cb) -> hasta == null ? null
                : cb.lessThan(root.get("fechaHora"), hasta.plusDays(1).atStartOfDay());
    }
}
