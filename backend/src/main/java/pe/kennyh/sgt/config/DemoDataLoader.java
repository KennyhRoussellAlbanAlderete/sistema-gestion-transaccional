package pe.kennyh.sgt.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.kennyh.sgt.domain.*;
import pe.kennyh.sgt.domain.Enums.*;
import pe.kennyh.sgt.repository.ComercioRepository;
import pe.kennyh.sgt.repository.IncidenciaRepository;
import pe.kennyh.sgt.repository.TerminalRepository;
import pe.kennyh.sgt.repository.TransaccionRepository;
import pe.kennyh.sgt.util.PanMasker;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Genera datos ficticios para los perfiles dev y test. Usa una semilla fija para que los
 * datos sean reproducibles. En SQL Server los datos de ejemplo se cargan con database/03_seed.sql.
 */
@Component
@Profile("dev | test")
@Order(2)
public class DemoDataLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private static final String[][] COMERCIOS = {
            {"20601234561", "Inversiones Andinas S.A.C.", "Café Miraflores", "5814", "Miraflores"},
            {"20601234562", "Distribuidora Norte E.I.R.L.", "Minimarket Los Olivos", "5411", "Los Olivos"},
            {"20601234563", "Farmacias Salud Total S.A.", "Botica Salud Total", "5912", "San Isidro"},
            {"20601234564", "Grifos del Pacífico S.A.C.", "Grifo Pacífico", "5541", "Callao"},
            {"20601234565", "Moda Urbana S.R.L.", "Urban Style", "5651", "Surco"},
            {"10456789012", "Ramírez Torres Luis Alberto", "Restaurante El Buen Sabor", "5812", "Ventanilla"},
    };
    private static final String[] MODELOS = {"Ingenico Move 5000", "Verifone V240m", "PAX A920"};
    private static final String[] BINES = {"454545", "411111", "550000", "520000", "377777", "360000"};
    private static final String[] RECHAZOS = {"05", "51", "54", "55", "61", "91"};

    private final ComercioRepository comercios;
    private final TerminalRepository terminales;
    private final TransaccionRepository transacciones;
    private final IncidenciaRepository incidencias;
    private final Clock clock;

    public DemoDataLoader(ComercioRepository comercios, TerminalRepository terminales,
                          TransaccionRepository transacciones, IncidenciaRepository incidencias, Clock clock) {
        this.comercios = comercios;
        this.terminales = terminales;
        this.transacciones = transacciones;
        this.incidencias = incidencias;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (comercios.count() > 0) {
            return;
        }
        Random rnd = new Random(42);
        LocalDate hoy = LocalDate.now(clock);
        List<Terminal> pos = new ArrayList<>();
        int tid = 1;
        for (String[] c : COMERCIOS) {
            Comercio comercio = comercios.save(new Comercio(c[0], c[1], c[2], c[3], c[4], hoy.minusMonths(18)));
            for (int i = 0; i < 2; i++) {
                pos.add(terminales.save(new Terminal(String.format("TID%05d", tid++), comercio,
                        MODELOS[rnd.nextInt(MODELOS.length)])));
            }
        }

        List<Transaccion> ventasAprobadas = new ArrayList<>();
        int secuencia = 1;
        for (int dia = 13; dia >= 0; dia--) {
            LocalDate fecha = hoy.minusDays(dia);
            int cantidad = 25 + rnd.nextInt(15);
            for (int n = 0; n < cantidad; n++) {
                Terminal t = pos.get(rnd.nextInt(pos.size()));
                LocalDateTime fh = fecha.atTime(8 + rnd.nextInt(13), rnd.nextInt(60), rnd.nextInt(60));
                int idxMarca = rnd.nextInt(BINES.length);
                MarcaTarjeta marca = marcaDe(idxMarca);
                String pan = BINES[idxMarca] + String.format("%010d", Math.abs(rnd.nextLong() % 10_000_000_000L));
                BigDecimal monto = BigDecimal.valueOf(5 + rnd.nextDouble() * 495).setScale(2, RoundingMode.HALF_UP);
                double p = rnd.nextDouble();
                EstadoTransaccion estado;
                String codigo;
                if (p < 0.86) {
                    estado = EstadoTransaccion.APROBADA;
                    codigo = "00";
                } else if (p < 0.98) {
                    estado = EstadoTransaccion.DENEGADA;
                    codigo = RECHAZOS[rnd.nextInt(RECHAZOS.length)];
                } else {
                    estado = EstadoTransaccion.PENDIENTE;
                    codigo = "91";
                }
                String auth = estado == EstadoTransaccion.APROBADA ? String.format("%06d", rnd.nextInt(1_000_000)) : null;
                Transaccion trx = transacciones.save(new Transaccion(referencia(fecha, secuencia++), t, marca,
                        TipoTransaccion.VENTA, estado, monto, Moneda.PEN, PanMasker.mask(pan), auth, codigo, fh));
                if (estado == EstadoTransaccion.APROBADA) {
                    ventasAprobadas.add(trx);
                }
            }
        }

        // Algunas devoluciones válidas y un caso inconsistente para la conciliación.
        for (int i = 0; i < 6; i++) {
            Transaccion venta = ventasAprobadas.get(rnd.nextInt(ventasAprobadas.size()));
            Transaccion dev = new Transaccion(referencia(venta.getFechaHora().toLocalDate(), secuencia++), venta.getTerminal(), venta.getMarca(),
                    TipoTransaccion.DEVOLUCION, EstadoTransaccion.APROBADA, venta.getMonto(), Moneda.PEN,
                    venta.getPanEnmascarado(), String.format("%06d", rnd.nextInt(1_000_000)), "00",
                    venta.getFechaHora().plusHours(2));
            dev.setTransaccionOrigen(venta);
            transacciones.save(dev);
        }
        Transaccion sinAuth = new Transaccion(referencia(hoy, secuencia++), pos.get(0), MarcaTarjeta.VISA,
                TipoTransaccion.VENTA, EstadoTransaccion.APROBADA, new BigDecimal("150.00"), Moneda.PEN,
                PanMasker.mask("4545450000001234"), null, "00", hoy.atTime(9, 15));
        transacciones.save(sinAuth);

        Comercio afectado = ventasAprobadas.get(0).getComercio();
        incidencias.save(new Incidencia(afectado, null, TipoIncidencia.TERMINAL_SIN_CONEXION,
                PrioridadIncidencia.ALTA, "POS sin conexión en caja 2",
                "El comercio reporta que el terminal no conecta con el autorizador desde la mañana.", "analista"));
        incidencias.save(new Incidencia(sinAuth.getComercio(), sinAuth, TipoIncidencia.CONCILIACION,
                PrioridadIncidencia.MEDIA, "Venta aprobada sin código de autorización",
                "Detectada en la conciliación diaria. Validar con el log del gateway.", "admin"));

        log.info("Datos de demostración cargados: {} comercios, {} terminales, {} transacciones",
                comercios.count(), terminales.count(), transacciones.count());
    }

    private static MarcaTarjeta marcaDe(int idxBin) {
        return switch (idxBin) {
            case 0, 1 -> MarcaTarjeta.VISA;
            case 2, 3 -> MarcaTarjeta.MASTERCARD;
            case 4 -> MarcaTarjeta.AMEX;
            default -> MarcaTarjeta.DINERS;
        };
    }

    private static String referencia(LocalDate fecha, int secuencia) {
        return String.format("%tY%<tm%<td%09d", fecha, secuencia);
    }
}
