package pe.kennyh.sgt.domain;

import jakarta.persistence.*;
import pe.kennyh.sgt.domain.Enums.EstadoComercio;

import java.time.LocalDate;

@Entity
@Table(name = "comercio")
public class Comercio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 11)
    private String ruc;

    @Column(name = "razon_social", nullable = false, length = 150)
    private String razonSocial;

    @Column(name = "nombre_comercial", nullable = false, length = 100)
    private String nombreComercial;

    /** Merchant Category Code (rubro del comercio). */
    @Column(nullable = false, length = 4)
    private String mcc;

    @Column(length = 60)
    private String distrito;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoComercio estado = EstadoComercio.ACTIVO;

    @Column(name = "fecha_afiliacion", nullable = false)
    private LocalDate fechaAfiliacion;

    protected Comercio() {
    }

    public Comercio(String ruc, String razonSocial, String nombreComercial, String mcc, String distrito,
                    LocalDate fechaAfiliacion) {
        this.ruc = ruc;
        this.razonSocial = razonSocial;
        this.nombreComercial = nombreComercial;
        this.mcc = mcc;
        this.distrito = distrito;
        this.fechaAfiliacion = fechaAfiliacion;
    }

    public Long getId() { return id; }
    public String getRuc() { return ruc; }
    public String getRazonSocial() { return razonSocial; }
    public String getNombreComercial() { return nombreComercial; }
    public String getMcc() { return mcc; }
    public String getDistrito() { return distrito; }
    public EstadoComercio getEstado() { return estado; }
    public LocalDate getFechaAfiliacion() { return fechaAfiliacion; }

    public void actualizar(String razonSocial, String nombreComercial, String mcc, String distrito,
                           EstadoComercio estado) {
        this.razonSocial = razonSocial;
        this.nombreComercial = nombreComercial;
        this.mcc = mcc;
        this.distrito = distrito;
        this.estado = estado;
    }
}
