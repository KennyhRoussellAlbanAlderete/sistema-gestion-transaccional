package pe.kennyh.sgt.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pe.kennyh.sgt.domain.Enums.EstadoComercio;
import pe.kennyh.sgt.dto.Dtos.ComercioRequest;
import pe.kennyh.sgt.dto.Dtos.ComercioResponse;
import pe.kennyh.sgt.dto.Dtos.PageResponse;
import pe.kennyh.sgt.dto.Dtos.TerminalResponse;
import pe.kennyh.sgt.service.ComercioService;

import java.util.List;

@RestController
@RequestMapping("/api/comercios")
public class ComercioController {

    private final ComercioService service;

    public ComercioController(ComercioService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<ComercioResponse> buscar(@RequestParam(required = false) String q,
                                                 @RequestParam(required = false) EstadoComercio estado,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return service.buscar(q, estado, Math.max(page, 0), Math.max(size, 1));
    }

    @GetMapping("/{id}")
    public ComercioResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @GetMapping("/{id}/terminales")
    public List<TerminalResponse> terminales(@PathVariable Long id) {
        return service.terminales(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ComercioResponse crear(@Valid @RequestBody ComercioRequest req) {
        return service.crear(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ComercioResponse actualizar(@PathVariable Long id, @Valid @RequestBody ComercioRequest req) {
        return service.actualizar(id, req);
    }
}
