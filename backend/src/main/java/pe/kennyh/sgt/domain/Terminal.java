package pe.kennyh.sgt.domain;

import jakarta.persistence.*;
import pe.kennyh.sgt.domain.Enums.EstadoTerminal;

@Entity
@Table(name = "terminal")
public class Terminal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identificador del POS (Terminal ID). */
    @Column(nullable = false, unique = true, length = 8)
    private String codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comercio_id")
    private Comercio comercio;

    @Column(nullable = false, length = 40)
    private String modelo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoTerminal estado = EstadoTerminal.ACTIVO;

    protected Terminal() {
    }

    public Terminal(String codigo, Comercio comercio, String modelo) {
        this.codigo = codigo;
        this.comercio = comercio;
        this.modelo = modelo;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public Comercio getComercio() { return comercio; }
    public String getModelo() { return modelo; }
    public EstadoTerminal getEstado() { return estado; }
}
