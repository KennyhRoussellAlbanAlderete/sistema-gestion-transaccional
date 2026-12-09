package pe.kennyh.sgt.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import pe.kennyh.sgt.domain.Enums.EstadoIncidencia;
import pe.kennyh.sgt.domain.Enums.PrioridadIncidencia;
import pe.kennyh.sgt.dto.Dtos.CambioEstadoRequest;
import pe.kennyh.sgt.dto.Dtos.IncidenciaRequest;
import pe.kennyh.sgt.dto.Dtos.IncidenciaResponse;
import pe.kennyh.sgt.dto.Dtos.PageResponse;
import pe.kennyh.sgt.service.IncidenciaService;

@RestController
@RequestMapping("/api/incidencias")
public class IncidenciaController {

    private final IncidenciaService service;

    public IncidenciaController(IncidenciaService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<IncidenciaResponse> buscar(@RequestParam(required = false) EstadoIncidencia estado,
                                                   @RequestParam(required = false) PrioridadIncidencia prioridad,
                                                   @RequestParam(required = false) Long comercioId,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        return service.buscar(estado, prioridad, comercioId, Math.max(page, 0), Math.max(size, 1));
    }

    @GetMapping("/{id}")
    public IncidenciaResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IncidenciaResponse registrar(@Valid @RequestBody IncidenciaRequest req,
                                        @AuthenticationPrincipal UserDetails user) {
        return service.registrar(req, user.getUsername());
    }

    @PatchMapping("/{id}/estado")
    public IncidenciaResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstadoRequest req) {
        return service.cambiarEstado(id, req);
    }
}
