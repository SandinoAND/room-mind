package com.roommind.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Personaje de apoyo que habita el refugio (HE-09).
 * Acompana al jugador durante la fase de preparacion, le da retroalimentacion
 * y, si cumple la condicion, le entrega un item de apoyo.
 */
@Entity
@Table(name = "personajes_refugio")
public class PersonajeRefugio {

    @Id
    @Column(length = 40)
    private String codigo;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false, length = 80)
    private String rol;

    @Column(nullable = false, length = 500)
    private String descripcion;

    @Column(nullable = false, length = 10)
    private String sprite;

    /** Racha de tareas cumplidas que exige el personaje para entregar su item. */
    @Column(nullable = false)
    private int rachaRequerida;

    /** Item que entrega al cumplirse la condicion; puede ser nulo. */
    @Column(length = 40)
    private String itemEntrega;

    /** Dias que deben pasar antes de poder recibir otro item del mismo personaje. */
    @Column(nullable = false)
    private int diasEntreEntregas;

    protected PersonajeRefugio() {
    }

    public PersonajeRefugio(String codigo, String nombre, String rol, String descripcion,
                            String sprite, int rachaRequerida, String itemEntrega,
                            int diasEntreEntregas) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.rol = rol;
        this.descripcion = descripcion;
        this.sprite = sprite;
        this.rachaRequerida = rachaRequerida;
        this.itemEntrega = itemEntrega;
        this.diasEntreEntregas = diasEntreEntregas;
    }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getRol() { return rol; }
    public String getDescripcion() { return descripcion; }
    public String getSprite() { return sprite; }
    public int getRachaRequerida() { return rachaRequerida; }
    public String getItemEntrega() { return itemEntrega; }
    public int getDiasEntreEntregas() { return diasEntreEntregas; }
}
