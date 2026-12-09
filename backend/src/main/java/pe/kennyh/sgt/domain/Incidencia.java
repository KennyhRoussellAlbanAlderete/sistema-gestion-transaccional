package pe.kennyh.sgt.domain;

import jakarta.persistence.*;
import pe.kennyh.sgt.domain.Enums.EstadoIncidencia;
import pe.kennyh.sgt.domain.Enums.PrioridadIncidencia;
import pe.kennyh.sgt.domain.Enums.TipoIncidencia;

import java.time.LocalDateTime;

@Entity
@Table(name = "incidencia")
public class Incidencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comercio_id")
    private Comercio comercio;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaccion_id")
    private Transaccion transaccion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private TipoIncidencia tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PrioridadIncidencia prioridad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoIncidencia estado = EstadoIncidencia.ABIERTA;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Column(length = 1000)
    private String solucion;

    @Column(name = "creado_por", nullable = false, length = 50)
    private String creadoPor;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @Column(name = "fecha_cierre")
    private LocalDateTime fechaCierre;

    protected Incidencia() {
    }

    public Incidencia(Comercio comercio, Transaccion transaccion, TipoIncidencia tipo,
                      PrioridadIncidencia prioridad, String titulo, String descripcion, String creadoPor) {
        this.comercio = comercio;
        this.transaccion = transaccion;
        this.tipo = tipo;
        this.prioridad = prioridad;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.creadoPor = creadoPor;
        this.fechaCreacion = LocalDateTime.now();
        this.fechaActualizacion = this.fechaCreacion;
    }

    /**
     * Cambia el estado validando el flujo permitido.
     *
     * @throws IllegalStateException si la transición no está permitida o falta la solución
     */
    public void cambiarEstado(EstadoIncidencia nuevo, String solucion) {
        if (!estado.puedeCambiarA(nuevo)) {
            throw new IllegalStateException("No se puede pasar de " + estado + " a " + nuevo);
        }
        if (nuevo == EstadoIncidencia.RESUELTA) {
            if (solucion == null || solucion.isBlank()) {
                throw new IllegalStateException("Para resolver la incidencia se debe registrar la solución");
            }
            this.solucion = solucion.trim();
        }
        this.estado = nuevo;
        this.fechaActualizacion = LocalDateTime.now();
        if (nuevo == EstadoIncidencia.CERRADA) {
            this.fechaCierre = this.fechaActualizacion;
        }
    }

    /** Código legible para el usuario, p. ej. INC-000042. */
    public String getCodigo() {
        return id == null ? null : String.format("INC-%06d", id);
    }

    public Long getId() { return id; }
    public Comercio getComercio() { return comercio; }
    public Transaccion getTransaccion() { return transaccion; }
    public TipoIncidencia getTipo() { return tipo; }
    public PrioridadIncidencia getPrioridad() { return prioridad; }
    public EstadoIncidencia getEstado() { return estado; }
    public String getTitulo() { return titulo; }
    public String getDescripcion() { return descripcion; }
    public String getSolucion() { return solucion; }
    public String getCreadoPor() { return creadoPor; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public LocalDateTime getFechaActualizacion() { return fechaActualizacion; }
    public LocalDateTime getFechaCierre() { return fechaCierre; }
}
