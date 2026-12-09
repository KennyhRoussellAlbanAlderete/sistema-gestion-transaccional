package pe.kennyh.sgt.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.kennyh.sgt.domain.Comercio;
import pe.kennyh.sgt.domain.Enums.EstadoComercio;
import pe.kennyh.sgt.dto.Dtos.ComercioRequest;
import pe.kennyh.sgt.dto.Dtos.ComercioResponse;
import pe.kennyh.sgt.dto.Dtos.PageResponse;
import pe.kennyh.sgt.dto.Dtos.TerminalResponse;
import pe.kennyh.sgt.repository.ComercioRepository;
import pe.kennyh.sgt.repository.TerminalRepository;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ComercioService {

    private final ComercioRepository comercios;
    private final TerminalRepository terminales;

    public ComercioService(ComercioRepository comercios, TerminalRepository terminales) {
        this.comercios = comercios;
        this.terminales = terminales;
    }

    public PageResponse<ComercioResponse> buscar(String q, EstadoComercio estado, int page, int size) {
        String filtro = (q == null || q.isBlank()) ? null : q.trim();
        var pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("nombreComercial"));
        return PageResponse.of(comercios.buscar(filtro, estado, pageable), ComercioResponse::from);
    }

    public ComercioResponse obtener(Long id) {
        return ComercioResponse.from(buscarEntidad(id));
    }

    public List<TerminalResponse> terminales(Long comercioId) {
        buscarEntidad(comercioId);
        return terminales.findByComercioIdOrderByCodigo(comercioId).stream().map(TerminalResponse::from).toList();
    }

    @Transactional
    public ComercioResponse crear(ComercioRequest req) {
        if (comercios.existsByRuc(req.ruc())) {
            throw new IllegalStateException("Ya existe un comercio con RUC " + req.ruc());
        }
        Comercio c = new Comercio(req.ruc(), req.razonSocial().trim(), req.nombreComercial().trim(), req.mcc(),
                req.distrito(), LocalDate.now());
        return ComercioResponse.from(comercios.save(c));
    }

    @Transactional
    public ComercioResponse actualizar(Long id, ComercioRequest req) {
        Comercio c = buscarEntidad(id);
        if (!c.getRuc().equals(req.ruc())) {
            throw new IllegalStateException("El RUC de un comercio no se puede modificar");
        }
        c.actualizar(req.razonSocial().trim(), req.nombreComercial().trim(), req.mcc(), req.distrito(),
                req.estado() == null ? c.getEstado() : req.estado());
        return ComercioResponse.from(c);
    }

    Comercio buscarEntidad(Long id) {
        return comercios.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Comercio " + id + " no encontrado"));
    }
}
