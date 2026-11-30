package com.roommind.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Fragmento de la historia del mundo de Room Mind: el mar de las cenizas,
 * los dioses y la montana sagrada (HE-04-HU01).
 *
 * <p>Se gestiona como catalogo estatico; cada victoria en una mazmorra
 * desbloquea el siguiente fragmento todavia no revelado.</p>
 */
@Entity
@Table(name = "lore")
public class FragmentoLore {

    @Id
    @Column(length = 40)
    private String codigo;

    /** Orden de revelacion de la historia principal. */
    @Column(nullable = false)
    private int orden;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(nullable = false, length = 2000)
    private String cuerpo;

    /** Nivel de la montana sagrada al que pertenece el fragmento. */
    @Column(nullable = false)
    private int nivelMontana;

    protected FragmentoLore() {
    }

    public FragmentoLore(String codigo, int orden, String titulo, String cuerpo, int nivelMontana) {
        this.codigo = codigo;
        this.orden = orden;
        this.titulo = titulo;
        this.cuerpo = cuerpo;
        this.nivelMontana = nivelMontana;
    }

    public String getCodigo() { return codigo; }
    public int getOrden() { return orden; }
    public String getTitulo() { return titulo; }
    public String getCuerpo() { return cuerpo; }
    public int getNivelMontana() { return nivelMontana; }
}
