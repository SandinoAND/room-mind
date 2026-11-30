package com.roommind.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Niveles de dificultad de una mision y su multiplicador de experiencia
 * (HE-03-HU02: "Cachorrito, Facil, Normal, Dificil, Vas a llorar sangre").
 */
@Entity
@Table(name = "niveles_dificultad")
public class NivelDificultad {

    @Id
    @Column(length = 30)
    private String codigo;

    @Column(nullable = false, length = 60)
    private String nombre;

    /** Multiplicador aplicado a la experiencia base de las tareas y la mazmorra. */
    @Column(nullable = false)
    private double multiplicadorExperiencia;

    /** Orden creciente de exigencia, usado para comparar dificultades. */
    @Column(nullable = false)
    private int orden;

    @Column(nullable = false, length = 10)
    private String icono;

    @Column(nullable = false, length = 20)
    private String color;

    protected NivelDificultad() {
    }

    public NivelDificultad(String codigo, String nombre, double multiplicadorExperiencia,
                           int orden, String icono, String color) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.multiplicadorExperiencia = multiplicadorExperiencia;
        this.orden = orden;
        this.icono = icono;
        this.color = color;
    }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public double getMultiplicadorExperiencia() { return multiplicadorExperiencia; }
    public int getOrden() { return orden; }
    public String getIcono() { return icono; }
    public String getColor() { return color; }
}
