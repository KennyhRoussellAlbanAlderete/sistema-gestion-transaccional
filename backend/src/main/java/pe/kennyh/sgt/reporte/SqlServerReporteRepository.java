package pe.kennyh.sgt.reporte;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import pe.kennyh.sgt.domain.Enums.MarcaTarjeta;
import pe.kennyh.sgt.dto.Dtos.HallazgoConciliacion;
import pe.kennyh.sgt.dto.Dtos.ResumenComercio;
import pe.kennyh.sgt.dto.Dtos.ResumenDashboard;
import pe.kennyh.sgt.dto.Dtos.ResumenMarca;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

/**
 * Implementación que delega en los procedimientos almacenados definidos en
 * {@code database/02_stored_procedures.sql}. Los parámetros se envían siempre enlazados.
 */
@Repository
@Profile("!dev & !test")
public class SqlServerReporteRepository implements ReporteRepository {

    private final JdbcTemplate jdbc;

    public SqlServerReporteRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public ResumenDashboard resumenDashboard(LocalDate desde, LocalDate hasta) {
        return jdbc.queryForObject("EXEC dbo.sp_resumen_dashboard @desde = ?, @hasta = ?",
                (rs, i) -> new ResumenDashboard(
                        rs.getLong("total_transacciones"),
                        rs.getLong("aprobadas"),
                        rs.getLong("denegadas"),
                        rs.getBigDecimal("monto_aprobado"),
                        rs.getBigDecimal("tasa_aprobacion"),
                        rs.getLong("incidencias_abiertas")),
                Date.valueOf(desde), Date.valueOf(hasta));
    }

    @Override
    public List<ResumenComercio> resumenPorComercio(LocalDate desde, LocalDate hasta) {
        return jdbc.query("EXEC dbo.sp_resumen_por_comercio @desde = ?, @hasta = ?",
                (rs, i) -> new ResumenComercio(
                        rs.getLong("comercio_id"),
                        rs.getString("comercio"),
                        rs.getString("ruc"),
                        rs.getLong("total_transacciones"),
                        rs.getLong("aprobadas"),
                        rs.getLong("denegadas"),
                        rs.getBigDecimal("monto_neto"),
                        rs.getBigDecimal("tasa_aprobacion")),
                Date.valueOf(desde), Date.valueOf(hasta));
    }

    @Override
    public List<ResumenMarca> resumenPorMarca(LocalDate desde, LocalDate hasta) {
        return jdbc.query("EXEC dbo.sp_resumen_por_marca @desde = ?, @hasta = ?",
                (rs, i) -> new ResumenMarca(
                        MarcaTarjeta.valueOf(rs.getString("marca")),
                        rs.getLong("total_transacciones"),
                        rs.getLong("aprobadas"),
                        rs.getBigDecimal("monto_aprobado")),
                Date.valueOf(desde), Date.valueOf(hasta));
    }

    @Override
    public List<HallazgoConciliacion> conciliacion(LocalDate fecha) {
        return jdbc.query("EXEC dbo.sp_conciliacion_diaria @fecha = ?",
                (rs, i) -> new HallazgoConciliacion(
                        rs.getString("tipo_hallazgo"),
                        rs.getLong("transaccion_id"),
                        rs.getString("referencia"),
                        rs.getString("comercio"),
                        rs.getBigDecimal("monto"),
                        rs.getString("detalle")),
                Date.valueOf(fecha));
    }
}
