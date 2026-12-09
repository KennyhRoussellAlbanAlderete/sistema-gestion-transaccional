package pe.kennyh.sgt.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.kennyh.sgt.domain.Comercio;
import pe.kennyh.sgt.domain.Enums.EstadoIncidencia;
import pe.kennyh.sgt.domain.Enums.PrioridadIncidencia;
import pe.kennyh.sgt.domain.Incidencia;
import pe.kennyh.sgt.domain.Transaccion;
import pe.kennyh.sgt.dto.Dtos.CambioEstadoRequest;
import pe.kennyh.sgt.dto.Dtos.IncidenciaRequest;
import pe.kennyh.sgt.dto.Dtos.IncidenciaResponse;
import pe.kennyh.sgt.dto.Dtos.PageResponse;
import pe.kennyh.sgt.repository.IncidenciaRepository;

@Service
@Transactional(readOnly = true)
public class IncidenciaService {

    private final IncidenciaRepository incidencias;
    private final ComercioService comercioService;
    private final TransaccionService transaccionService;

    public IncidenciaService(IncidenciaRepository incidencias, ComercioService comercioService,
                             TransaccionService transaccionService) {
        this.incidencias = incidencias;
        this.comercioService = comercioService;
        this.transaccionService = transaccionService;
    }

    public PageResponse<IncidenciaResponse> buscar(EstadoIncidencia estado, PrioridadIncidencia prioridad,
                                                   Long comercioId, int page, int size) {
        var pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "fechaCreacion"));
        return PageResponse.of(incidencias.buscar(estado, prioridad, comercioId, pageable), IncidenciaResponse::from);
    }

    public IncidenciaResponse obtener(Long id) {
        return IncidenciaResponse.from(buscarEntidad(id));
    }

    @Transactional
    public IncidenciaResponse registrar(IncidenciaRequest req, String usuario) {
        Comercio comercio = comercioService.buscarEntidad(req.comercioId());
        Transaccion trx = null;
        if (req.transaccionId() != null) {
            trx = transaccionService.buscarEntidad(req.transaccionId());
            if (!trx.getComercio().getId().equals(comercio.getId())) {
                throw new IllegalArgumentException("La transacción no pertenece al comercio indicado");
            }
        }
        Incidencia i = new Incidencia(comercio, trx, req.tipo(), req.prioridad(), req.titulo().trim(),
                req.descripcion().trim(), usuario);
        return IncidenciaResponse.from(incidencias.save(i));
    }

    @Transactional
    public IncidenciaResponse cambiarEstado(Long id, CambioEstadoRequest req) {
        Incidencia i = buscarEntidad(id);
        i.cambiarEstado(req.estado(), req.solucion());
        return IncidenciaResponse.from(i);
    }

    private Incidencia buscarEntidad(Long id) {
        return incidencias.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Incidencia " + id + " no encontrada"));
    }
}
