package pe.kennyh.sgt.reporte;

import pe.kennyh.sgt.dto.Dtos.HallazgoConciliacion;
import pe.kennyh.sgt.dto.Dtos.ResumenComercio;
import pe.kennyh.sgt.dto.Dtos.ResumenDashboard;
import pe.kennyh.sgt.dto.Dtos.ResumenMarca;

import java.time.LocalDate;
import java.util.List;

/**
 * Consultas de reporte. En producción se resuelven con procedimientos almacenados de SQL Server
 * ({@link SqlServerReporteRepository}); en desarrollo y pruebas con JPA sobre H2
 * ({@link JpaReporteRepository}).
 */
public interface ReporteRepository {

    ResumenDashboard resumenDashboard(LocalDate desde, LocalDate hasta);

    List<ResumenComercio> resumenPorComercio(LocalDate desde, LocalDate hasta);

    List<ResumenMarca> resumenPorMarca(LocalDate desde, LocalDate hasta);

    List<HallazgoConciliacion> conciliacion(LocalDate fecha);
}
