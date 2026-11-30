package com.roommind.catalogo;

import com.roommind.shared.Enums;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Logro o insignia que se desbloquea al alcanzar un hito (HE-05-HU06). */
@Entity
@Table(name = "logros")
public class LogroCatalogo {

    @Id
    @Column(length = 40)
    private String codigo;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false, length = 300)
    private String descripcion;

    @Column(nullable = false, length = 10)
    private String icono;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.CondicionLogro condicion;

    /** Valor que debe alcanzar la condicion para desbloquear el logro. */
    @Column(nullable = false)
    private int valorRequerido;

    protected LogroCatalogo() {
    }

    public LogroCatalogo(String codigo, String nombre, String descripcion, String icono,
                         Enums.CondicionLogro condicion, int valorRequerido) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.icono = icono;
        this.condicion = condicion;
        this.valorRequerido = valorRequerido;
    }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public String getIcono() { return icono; }
    public Enums.CondicionLogro getCondicion() { return condicion; }
    public int getValorRequerido() { return valorRequerido; }
}
