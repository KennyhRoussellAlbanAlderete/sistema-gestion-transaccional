package pe.kennyh.sgt.web;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.kennyh.sgt.dto.Dtos.HallazgoConciliacion;
import pe.kennyh.sgt.dto.Dtos.ResumenComercio;
import pe.kennyh.sgt.dto.Dtos.ResumenDashboard;
import pe.kennyh.sgt.dto.Dtos.ResumenMarca;
import pe.kennyh.sgt.reporte.ReporteRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    private static final long MAX_DIAS = 92;

    private final ReporteRepository reportes;
    private final Clock clock;

    public ReporteController(ReporteRepository reportes, Clock clock) {
        this.reportes = reportes;
        this.clock = clock;
    }

    @GetMapping("/dashboard")
    public ResumenDashboard dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        Rango r = rango(desde, hasta);
        return reportes.resumenDashboard(r.desde(), r.hasta());
    }

    @GetMapping("/por-comercio")
    public List<ResumenComercio> porComercio(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        Rango r = rango(desde, hasta);
        return reportes.resumenPorComercio(r.desde(), r.hasta());
    }

    @GetMapping("/por-marca")
    public List<ResumenMarca> porMarca(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        Rango r = rango(desde, hasta);
        return reportes.resumenPorMarca(r.desde(), r.hasta());
    }

    @GetMapping("/conciliacion")
    public List<HallazgoConciliacion> conciliacion(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return reportes.conciliacion(fecha == null ? LocalDate.now(clock) : fecha);
    }

    private record Rango(LocalDate desde, LocalDate hasta) {
    }

    /** Por defecto: últimos 7 días. Se limita el rango para proteger la base de datos. */
    private Rango rango(LocalDate desde, LocalDate hasta) {
        LocalDate h = hasta == null ? LocalDate.now(clock) : hasta;
        LocalDate d = desde == null ? h.minusDays(6) : desde;
        if (d.isAfter(h)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }
        if (ChronoUnit.DAYS.between(d, h) > MAX_DIAS) {
            throw new IllegalArgumentException("El rango máximo permitido es de " + MAX_DIAS + " días");
        }
        return new Rango(d, h);
    }
}
