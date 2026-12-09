package pe.kennyh.sgt.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.kennyh.sgt.domain.Enums.EstadoTransaccion;
import pe.kennyh.sgt.domain.Enums.MarcaTarjeta;
import pe.kennyh.sgt.domain.Enums.TipoTransaccion;
import pe.kennyh.sgt.domain.Transaccion;
import pe.kennyh.sgt.dto.Dtos.PageResponse;
import pe.kennyh.sgt.dto.Dtos.TransaccionResponse;
import pe.kennyh.sgt.repository.TransaccionRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

import static pe.kennyh.sgt.repository.TransaccionSpecs.*;

@Service
@Transactional(readOnly = true)
public class TransaccionService {

    private final TransaccionRepository transacciones;
    private final Clock clock;

    public TransaccionService(TransaccionRepository transacciones, Clock clock) {
        this.transacciones = transacciones;
        this.clock = clock;
    }

    public record Filtro(Long comercioId, EstadoTransaccion estado, MarcaTarjeta marca, TipoTransaccion tipo,
                         String referencia, LocalDate desde, LocalDate hasta) {
    }

    public PageResponse<TransaccionResponse> buscar(Filtro f, int page, int size) {
        if (f.desde() != null && f.hasta() != null && f.desde().isAfter(f.hasta())) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }
        Specification<Transaccion> spec = Specification.where(comercio(f.comercioId()))
                .and(estado(f.estado()))
                .and(marca(f.marca()))
                .and(tipo(f.tipo()))
                .and(referencia(f.referencia()))
                .and(desde(f.desde()))
                .and(hasta(f.hasta()));
        var pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "fechaHora"));
        return PageResponse.of(transacciones.findAll(spec, pageable), TransaccionResponse::from);
    }

    public TransaccionResponse obtener(Long id) {
        return TransaccionResponse.from(buscarEntidad(id));
    }

    /**
     * Anula una venta aprobada del mismo día. La venta queda REVERSADA y se registra
     * una operación de ANULACION vinculada a ella.
     */
    @Transactional
    public TransaccionResponse anular(Long ventaId) {
        Transaccion venta = buscarEntidad(ventaId);
        if (venta.getTipo() != TipoTransaccion.VENTA) {
            throw new IllegalStateException("Solo se pueden anular ventas");
        }
        if (venta.getEstado() != EstadoTransaccion.APROBADA) {
            throw new IllegalStateException("Solo se pueden anular ventas aprobadas (estado actual: "
                    + venta.getEstado() + ")");
        }
        LocalDateTime ahora = LocalDateTime.now(clock);
        if (!venta.getFechaHora().toLocalDate().equals(ahora.toLocalDate())) {
            throw new IllegalStateException("La anulación solo procede el mismo día; registre una devolución");
        }
        if (transacciones.existsByTransaccionOrigenIdAndTipo(ventaId, TipoTransaccion.ANULACION)) {
            throw new IllegalStateException("La venta ya tiene una anulación registrada");
        }
        Transaccion anulacion = new Transaccion(nuevaReferencia(ahora), venta.getTerminal(), venta.getMarca(),
                TipoTransaccion.ANULACION, EstadoTransaccion.APROBADA, venta.getMonto(), venta.getMoneda(),
                venta.getPanEnmascarado(), codigoAutorizacion(), "00", ahora);
        anulacion.setTransaccionOrigen(venta);
        venta.marcarReversada();
        return TransaccionResponse.from(transacciones.save(anulacion));
    }

    Transaccion buscarEntidad(Long id) {
        return transacciones.findWithDetalleById(id)
                .orElseThrow(() -> new EntityNotFoundException("Transacción " + id + " no encontrada"));
    }

    private static String nuevaReferencia(LocalDateTime ahora) {
        return String.format("%tY%<tm%<td%09d", ahora, ThreadLocalRandom.current().nextInt(1_000_000_000));
    }

    private static String codigoAutorizacion() {
        return String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    }
}
