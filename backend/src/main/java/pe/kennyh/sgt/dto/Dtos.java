package pe.kennyh.sgt.dto;

import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page;
import pe.kennyh.sgt.domain.*;
import pe.kennyh.sgt.domain.Enums.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;

/**
 * DTOs de entrada y salida de la API. Las entidades JPA nunca se exponen directamente.
 */
public final class Dtos {

    private Dtos() {
    }

    // ---------- Genéricos ----------

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
            return new PageResponse<>(page.getContent().stream().map(mapper).toList(),
                    page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
        }
    }

    // ---------- Auth ----------

    public record LoginRequest(
            @NotBlank @Size(max = 50) String username,
            @NotBlank @Size(max = 100) String password) {
    }

    public record LoginResponse(String token, String username, String nombreCompleto, Rol rol, long expiraEnSegundos) {
    }

    // ---------- Comercios ----------

    public record ComercioRequest(
            @NotBlank @Pattern(regexp = "^(10|20)\\d{9}$", message = "RUC inválido") String ruc,
            @NotBlank @Size(max = 150) String razonSocial,
            @NotBlank @Size(max = 100) String nombreComercial,
            @NotBlank @Pattern(regexp = "^\\d{4}$", message = "MCC debe tener 4 dígitos") String mcc,
            @Size(max = 60) String distrito,
            EstadoComercio estado) {
    }

    public record ComercioResponse(Long id, String ruc, String razonSocial, String nombreComercial, String mcc,
                                   String distrito, EstadoComercio estado, LocalDate fechaAfiliacion) {
        public static ComercioResponse from(Comercio c) {
            return new ComercioResponse(c.getId(), c.getRuc(), c.getRazonSocial(), c.getNombreComercial(),
                    c.getMcc(), c.getDistrito(), c.getEstado(), c.getFechaAfiliacion());
        }
    }

    public record TerminalResponse(Long id, String codigo, String modelo, EstadoTerminal estado) {
        public static TerminalResponse from(Terminal t) {
            return new TerminalResponse(t.getId(), t.getCodigo(), t.getModelo(), t.getEstado());
        }
    }

    // ---------- Transacciones ----------

    public record TransaccionResponse(Long id, String referencia, Long comercioId, String comercio,
                                      String terminal, MarcaTarjeta marca, TipoTransaccion tipo,
                                      EstadoTransaccion estado, BigDecimal monto, Moneda moneda,
                                      String panEnmascarado, String codigoAutorizacion, String codigoRespuesta,
                                      String descripcionRespuesta, LocalDateTime fechaHora,
                                      String referenciaOrigen) {
        public static TransaccionResponse from(Transaccion t) {
            return new TransaccionResponse(t.getId(), t.getReferencia(), t.getComercio().getId(),
                    t.getComercio().getNombreComercial(), t.getTerminal().getCodigo(), t.getMarca(), t.getTipo(),
                    t.getEstado(), t.getMonto(), t.getMoneda(), t.getPanEnmascarado(), t.getCodigoAutorizacion(),
                    t.getCodigoRespuesta(), CodigosRespuesta.descripcion(t.getCodigoRespuesta()), t.getFechaHora(),
                    t.getTransaccionOrigen() == null ? null : t.getTransaccionOrigen().getReferencia());
        }
    }

    public record AnulacionRequest(@NotBlank @Size(max = 200) String motivo) {
    }

    // ---------- Incidencias ----------

    public record IncidenciaRequest(
            @NotNull Long comercioId,
            Long transaccionId,
            @NotNull TipoIncidencia tipo,
            @NotNull PrioridadIncidencia prioridad,
            @NotBlank @Size(max = 120) String titulo,
            @NotBlank @Size(max = 1000) String descripcion) {
    }

    public record CambioEstadoRequest(@NotNull EstadoIncidencia estado, @Size(max = 1000) String solucion) {
    }

    public record IncidenciaResponse(Long id, String codigo, Long comercioId, String comercio,
                                     String referenciaTransaccion, TipoIncidencia tipo,
                                     PrioridadIncidencia prioridad, EstadoIncidencia estado, String titulo,
                                     String descripcion, String solucion, String creadoPor,
                                     LocalDateTime fechaCreacion, LocalDateTime fechaActualizacion,
                                     LocalDateTime fechaCierre) {
        public static IncidenciaResponse from(Incidencia i) {
            return new IncidenciaResponse(i.getId(), i.getCodigo(), i.getComercio().getId(),
                    i.getComercio().getNombreComercial(),
                    i.getTransaccion() == null ? null : i.getTransaccion().getReferencia(),
                    i.getTipo(), i.getPrioridad(), i.getEstado(), i.getTitulo(), i.getDescripcion(),
                    i.getSolucion(), i.getCreadoPor(), i.getFechaCreacion(), i.getFechaActualizacion(),
                    i.getFechaCierre());
        }
    }

    // ---------- Reportes ----------

    public record ResumenDashboard(long totalTransacciones, long aprobadas, long denegadas,
                                   BigDecimal montoAprobado, BigDecimal tasaAprobacion,
                                   long incidenciasAbiertas) {
    }

    public record ResumenComercio(Long comercioId, String comercio, String ruc, long totalTransacciones,
                                  long aprobadas, long denegadas, BigDecimal montoNeto,
                                  BigDecimal tasaAprobacion) {
    }

    public record ResumenMarca(MarcaTarjeta marca, long totalTransacciones, long aprobadas,
                               BigDecimal montoAprobado) {
    }

    public record HallazgoConciliacion(String tipoHallazgo, Long transaccionId, String referencia,
                                       String comercio, BigDecimal monto, String detalle) {
    }
}
