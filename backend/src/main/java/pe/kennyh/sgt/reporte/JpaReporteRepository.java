package pe.kennyh.sgt.reporte;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import pe.kennyh.sgt.domain.Comercio;
import pe.kennyh.sgt.domain.Enums.*;
import pe.kennyh.sgt.domain.Transaccion;
import pe.kennyh.sgt.dto.Dtos.HallazgoConciliacion;
import pe.kennyh.sgt.dto.Dtos.ResumenComercio;
import pe.kennyh.sgt.dto.Dtos.ResumenDashboard;
import pe.kennyh.sgt.dto.Dtos.ResumenMarca;
import pe.kennyh.sgt.repository.IncidenciaRepository;
import pe.kennyh.sgt.repository.TransaccionRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Implementación portable (H2) que replica la lógica de los procedimientos almacenados.
 * Se usa en los perfiles {@code dev} y {@code test}.
 */
@Repository
@Profile("dev | test")
@Transactional(readOnly = true)
public class JpaReporteRepository implements ReporteRepository {

    private static final Set<EstadoIncidencia> ABIERTAS =
            EnumSet.of(EstadoIncidencia.ABIERTA, EstadoIncidencia.EN_PROCESO, EstadoIncidencia.ESCALADA);

    private final TransaccionRepository transacciones;
    private final IncidenciaRepository incidencias;

    public JpaReporteRepository(TransaccionRepository transacciones, IncidenciaRepository incidencias) {
        this.transacciones = transacciones;
        this.incidencias = incidencias;
    }

    private List<Transaccion> enSoles(LocalDate desde, LocalDate hasta) {
        return transacciones.findEnRango(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay()).stream()
                .filter(t -> t.getMoneda() == Moneda.PEN)
                .toList();
    }

    @Override
    public ResumenDashboard resumenDashboard(LocalDate desde, LocalDate hasta) {
        List<Transaccion> lista = enSoles(desde, hasta);
        long aprobadas = contar(lista, EstadoTransaccion.APROBADA);
        long denegadas = contar(lista, EstadoTransaccion.DENEGADA);
        BigDecimal montoAprobado = sumar(lista, t -> t.getTipo() == TipoTransaccion.VENTA
                && t.getEstado() == EstadoTransaccion.APROBADA);
        return new ResumenDashboard(lista.size(), aprobadas, denegadas, montoAprobado,
                tasa(aprobadas, denegadas), incidencias.countByEstadoIn(ABIERTAS));
    }

    @Override
    public List<ResumenComercio> resumenPorComercio(LocalDate desde, LocalDate hasta) {
        Map<Comercio, List<Transaccion>> porComercio = enSoles(desde, hasta).stream()
                .collect(Collectors.groupingBy(Transaccion::getComercio));
        return porComercio.entrySet().stream()
                .map(e -> {
                    List<Transaccion> l = e.getValue();
                    long aprobadas = contar(l, EstadoTransaccion.APROBADA);
                    long denegadas = contar(l, EstadoTransaccion.DENEGADA);
                    BigDecimal ventas = sumar(l, t -> t.getTipo() == TipoTransaccion.VENTA
                            && (t.getEstado() == EstadoTransaccion.APROBADA
                            || t.getEstado() == EstadoTransaccion.REVERSADA));
                    BigDecimal reversos = sumar(l, t -> t.getTipo() != TipoTransaccion.VENTA
                            && t.getEstado() == EstadoTransaccion.APROBADA);
                    Comercio c = e.getKey();
                    return new ResumenComercio(c.getId(), c.getNombreComercial(), c.getRuc(), l.size(),
                            aprobadas, denegadas, ventas.subtract(reversos), tasa(aprobadas, denegadas));
                })
                .sorted(Comparator.comparing(ResumenComercio::montoNeto).reversed())
                .toList();
    }

    @Override
    public List<ResumenMarca> resumenPorMarca(LocalDate desde, LocalDate hasta) {
        Map<MarcaTarjeta, List<Transaccion>> porMarca = enSoles(desde, hasta).stream()
                .collect(Collectors.groupingBy(Transaccion::getMarca, () -> new EnumMap<>(MarcaTarjeta.class),
                        Collectors.toList()));
        return porMarca.entrySet().stream()
                .map(e -> new ResumenMarca(e.getKey(), e.getValue().size(),
                        contar(e.getValue(), EstadoTransaccion.APROBADA),
                        sumar(e.getValue(), t -> t.getTipo() == TipoTransaccion.VENTA
                                && t.getEstado() == EstadoTransaccion.APROBADA)))
                .sorted(Comparator.comparing(ResumenMarca::montoAprobado).reversed())
                .toList();
    }

    @Override
    public List<HallazgoConciliacion> conciliacion(LocalDate fecha) {
        List<HallazgoConciliacion> hallazgos = new ArrayList<>();
        for (Transaccion t : transacciones.findEnRango(fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay())) {
            String comercio = t.getComercio().getNombreComercial();
            if (t.getEstado() == EstadoTransaccion.APROBADA && t.getCodigoAutorizacion() == null) {
                hallazgos.add(h("APROBADA_SIN_AUTORIZACION", t, comercio,
                        "Transacción aprobada sin código de autorización"));
            }
            if ((t.getEstado() == EstadoTransaccion.APROBADA) != "00".equals(t.getCodigoRespuesta())) {
                hallazgos.add(h("CODIGO_INCONSISTENTE", t, comercio,
                        "Estado " + t.getEstado() + " con código de respuesta " + t.getCodigoRespuesta()));
            }
            if (t.getEstado() == EstadoTransaccion.PENDIENTE) {
                hallazgos.add(h("PENDIENTE_SIN_RESPUESTA", t, comercio,
                        "Transacción pendiente sin respuesta del autorizador"));
            }
            if (t.getTipo() != TipoTransaccion.VENTA) {
                if (t.getTransaccionOrigen() == null) {
                    hallazgos.add(h("REVERSO_SIN_ORIGEN", t, comercio,
                            t.getTipo() + " sin venta original asociada"));
                } else if (t.getMonto().compareTo(t.getTransaccionOrigen().getMonto()) > 0) {
                    hallazgos.add(h("MONTO_EXCEDE_ORIGEN", t, comercio,
                            "Monto mayor a la venta original " + t.getTransaccionOrigen().getReferencia()));
                }
            }
        }
        hallazgos.sort(Comparator.comparing(HallazgoConciliacion::tipoHallazgo)
                .thenComparing(HallazgoConciliacion::transaccionId));
        return hallazgos;
    }

    private static HallazgoConciliacion h(String tipo, Transaccion t, String comercio, String detalle) {
        return new HallazgoConciliacion(tipo, t.getId(), t.getReferencia(), comercio, t.getMonto(), detalle);
    }

    private static long contar(List<Transaccion> l, EstadoTransaccion estado) {
        return l.stream().filter(t -> t.getEstado() == estado).count();
    }

    private static BigDecimal sumar(List<Transaccion> l, java.util.function.Predicate<Transaccion> filtro) {
        return l.stream().filter(filtro).map(Transaccion::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static BigDecimal tasa(long aprobadas, long denegadas) {
        long base = aprobadas + denegadas;
        if (base == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return BigDecimal.valueOf(aprobadas * 100L).divide(BigDecimal.valueOf(base), 2, RoundingMode.HALF_UP);
    }
}
