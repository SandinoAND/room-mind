package com.roommind.catalogo;

import com.roommind.shared.Enums;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Evento especial que puede aparecer durante la preparacion (HE-12-HU01).
 * Cada evento define su probabilidad de aparicion y el efecto que aplica.
 */
@Entity
@Table(name = "eventos_especiales")
public class EventoCatalogo {

    @Id
    @Column(length = 40)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 700)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.TipoEfecto tipoEfecto;

    /** Experiencia extra, o codigo numerico del reto segun el tipo de efecto. */
    @Column(nullable = false)
    private int valorEfecto;

    /** Item entregado cuando el efecto es ENTREGA_ITEM. */
    @Column(length = 40)
    private String itemEntrega;

    /** Probabilidad de aparicion, entre 0 y 100. */
    @Column(nullable = false)
    private int probabilidad;

    @Column(nullable = false, length = 10)
    private String sprite;

    /** Dias minimos entre dos apariciones de este evento para el mismo usuario. */
    @Column(nullable = false)
    private int diasEntreApariciones;

    protected EventoCatalogo() {
    }

    public EventoCatalogo(String codigo, String nombre, String descripcion,
                          Enums.TipoEfecto tipoEfecto, int valorEfecto, String itemEntrega,
                          int probabilidad, String sprite, int diasEntreApariciones) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.tipoEfecto = tipoEfecto;
        this.valorEfecto = valorEfecto;
        this.itemEntrega = itemEntrega;
        this.probabilidad = probabilidad;
        this.sprite = sprite;
        this.diasEntreApariciones = diasEntreApariciones;
    }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public Enums.TipoEfecto getTipoEfecto() { return tipoEfecto; }
    public int getValorEfecto() { return valorEfecto; }
    public String getItemEntrega() { return itemEntrega; }
    public int getProbabilidad() { return probabilidad; }
    public String getSprite() { return sprite; }
    public int getDiasEntreApariciones() { return diasEntreApariciones; }
}
