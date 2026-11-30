package com.roommind.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Personaje que fue derrotado en la montana (HE-09-HU04).
 * Su galeria existe para dimensionar el riesgo de rendirse.
 */
@Entity
@Table(name = "caidos")
public class Caido {

    @Id
    @Column(length = 40)
    private String codigo;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false, length = 1200)
    private String historia;

    @Column(nullable = false, length = 300)
    private String motivoCaida;

    @Column(nullable = false, length = 10)
    private String sprite;

    /** Nivel de la montana en el que cayo. */
    @Column(nullable = false)
    private int nivelMontana;

    protected Caido() {
    }

    public Caido(String codigo, String nombre, String historia, String motivoCaida,
                 String sprite, int nivelMontana) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.historia = historia;
        this.motivoCaida = motivoCaida;
        this.sprite = sprite;
        this.nivelMontana = nivelMontana;
    }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getHistoria() { return historia; }
    public String getMotivoCaida() { return motivoCaida; }
    public String getSprite() { return sprite; }
    public int getNivelMontana() { return nivelMontana; }
}
