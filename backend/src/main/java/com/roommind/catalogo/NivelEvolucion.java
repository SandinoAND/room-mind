package com.roommind.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Define en que nivel cambia la apariencia del avatar (HE-02-HU04).
 * Tabla de configuracion exigida por la especificacion tecnica de la historia.
 */
@Entity
@Table(name = "niveles_evolucion")
public class NivelEvolucion {

    @Id
    private int nivel;

    /** Etapa visual que el frontend dibuja a partir de este nivel. */
    @Column(nullable = false)
    private int etapaVisual;

    @Column(nullable = false, length = 80)
    private String titulo;

    @Column(nullable = false, length = 300)
    private String descripcion;

    protected NivelEvolucion() {
    }

    public NivelEvolucion(int nivel, int etapaVisual, String titulo, String descripcion) {
        this.nivel = nivel;
        this.etapaVisual = etapaVisual;
        this.titulo = titulo;
        this.descripcion = descripcion;
    }

    public int getNivel() { return nivel; }
    public int getEtapaVisual() { return etapaVisual; }
    public String getTitulo() { return titulo; }
    public String getDescripcion() { return descripcion; }
}
