package pe.kennyh.sgt.domain;

import jakarta.persistence.*;
import pe.kennyh.sgt.domain.Enums.EstadoTransaccion;
import pe.kennyh.sgt.domain.Enums.MarcaTarjeta;
import pe.kennyh.sgt.domain.Enums.Moneda;
import pe.kennyh.sgt.domain.Enums.TipoTransaccion;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transaccion", indexes = {
        @Index(name = "ix_transaccion_fecha", columnList = "fecha_hora"),
        @Index(name = "ix_transaccion_comercio_fecha", columnList = "comercio_id, fecha_hora")
})
public class Transaccion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Número de referencia único de la operación. */
    @Column(nullable = false, unique = true, length = 20)
    private String referencia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comercio_id")
    private Comercio comercio;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "terminal_id")
    private Terminal terminal;

    /** Venta original cuando la operación es una anulación o devolución. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaccion_origen_id")
    private Transaccion transaccionOrigen;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private MarcaTarjeta marca;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private TipoTransaccion tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoTransaccion estado;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 3)
    private Moneda moneda;

    /** Nunca se almacena el PAN completo: solo BIN + últimos 4 dígitos. */
    @Column(name = "pan_enmascarado", nullable = false, length = 19)
    private String panEnmascarado;

    @Column(name = "codigo_autorizacion", length = 6)
    private String codigoAutorizacion;

    @Column(name = "codigo_respuesta", nullable = false, length = 2)
    private String codigoRespuesta;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    protected Transaccion() {
    }

    public Transaccion(String referencia, Terminal terminal, MarcaTarjeta marca, TipoTransaccion tipo,
                       EstadoTransaccion estado, BigDecimal monto, Moneda moneda, String panEnmascarado,
                       String codigoAutorizacion, String codigoRespuesta, LocalDateTime fechaHora) {
        this.referencia = referencia;
        this.terminal = terminal;
        this.comercio = terminal.getComercio();
        this.marca = marca;
        this.tipo = tipo;
        this.estado = estado;
        this.monto = monto;
        this.moneda = moneda;
        this.panEnmascarado = panEnmascarado;
        this.codigoAutorizacion = codigoAutorizacion;
        this.codigoRespuesta = codigoRespuesta;
        this.fechaHora = fechaHora;
    }

    public void setTransaccionOrigen(Transaccion origen) { this.transaccionOrigen = origen; }
    public void marcarReversada() { this.estado = EstadoTransaccion.REVERSADA; }

    public Long getId() { return id; }
    public String getReferencia() { return referencia; }
    public Comercio getComercio() { return comercio; }
    public Terminal getTerminal() { return terminal; }
    public Transaccion getTransaccionOrigen() { return transaccionOrigen; }
    public MarcaTarjeta getMarca() { return marca; }
    public TipoTransaccion getTipo() { return tipo; }
    public EstadoTransaccion getEstado() { return estado; }
    public BigDecimal getMonto() { return monto; }
    public Moneda getMoneda() { return moneda; }
    public String getPanEnmascarado() { return panEnmascarado; }
    public String getCodigoAutorizacion() { return codigoAutorizacion; }
    public String getCodigoRespuesta() { return codigoRespuesta; }
    public LocalDateTime getFechaHora() { return fechaHora; }
}
