package pe.kennyh.sgt.web;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import pe.kennyh.sgt.domain.Enums.EstadoTransaccion;
import pe.kennyh.sgt.domain.Enums.MarcaTarjeta;
import pe.kennyh.sgt.domain.Enums.TipoTransaccion;
import pe.kennyh.sgt.dto.Dtos.AnulacionRequest;
import pe.kennyh.sgt.dto.Dtos.PageResponse;
import pe.kennyh.sgt.dto.Dtos.TransaccionResponse;
import pe.kennyh.sgt.service.TransaccionService;
import pe.kennyh.sgt.service.TransaccionService.Filtro;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/transacciones")
public class TransaccionController {

    private static final Logger audit = LoggerFactory.getLogger("AUDITORIA");

    private final TransaccionService service;

    public TransaccionController(TransaccionService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<TransaccionResponse> buscar(
            @RequestParam(required = false) Long comercioId,
            @RequestParam(required = false) EstadoTransaccion estado,
            @RequestParam(required = false) MarcaTarjeta marca,
            @RequestParam(required = false) TipoTransaccion tipo,
            @RequestParam(required = false) String referencia,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var filtro = new Filtro(comercioId, estado, marca, tipo, referencia, desde, hasta);
        return service.buscar(filtro, Math.max(page, 0), Math.max(size, 1));
    }

    @GetMapping("/{id}")
    public TransaccionResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping("/{id}/anulacion")
    @PreAuthorize("hasRole('ADMIN')")
    public TransaccionResponse anular(@PathVariable Long id, @Valid @RequestBody AnulacionRequest req,
                                      @AuthenticationPrincipal UserDetails user) {
        TransaccionResponse anulacion = service.anular(id);
        audit.info("Anulación {} de transacción {} por {}. Motivo: {}", anulacion.referencia(), id,
                user.getUsername(), req.motivo().replaceAll("[\\r\\n]", " "));
        return anulacion;
    }
}
