package com.roommind.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Categoria de un objetivo (HE-11-HU01): estudios, metas economicas, idiomas,
 * habilidades blandas y proyectos personales.
 *
 * <p>La categoria determina la dificultad base, la ambientacion de la mazmorra
 * y las plantillas con las que se genera el enemigo (HE-11-HU03, HE-04-HU04).</p>
 */
@Entity
@Table(name = "categorias_objetivo")
public class CategoriaObjetivo {

    @Id
    @Column(length = 30)
    private String codigo;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false, length = 300)
    private String descripcion;

    /** Dificultad base de la categoria, en escala 0-100. */
    @Column(nullable = false)
    private int dificultadBase;

    @Column(nullable = false, length = 120)
    private String ambienteMazmorra;

    /** Plantilla del nombre del enemigo; admite el marcador {objetivo}. */
    @Column(nullable = false, length = 120)
    private String plantillaNombreEnemigo;

    /** Plantilla de la biografia narrativa del enemigo. */
    @Column(nullable = false, length = 600)
    private String plantillaBiografiaEnemigo;

    @Column(nullable = false, length = 10)
    private String icono;

    @Column(nullable = false, length = 20)
    private String color;

    /** Horas de la ventana valida para registrar el cumplimiento de una tarea. */
    @Column(nullable = false)
    private int ventanaCumplimientoHoras;

    /** Si la categoria exige adjuntar una nota o evidencia (HE-10-HU02). */
    @Column(nullable = false)
    private boolean requiereEvidencia;

    protected CategoriaObjetivo() {
    }

    public CategoriaObjetivo(String codigo, String nombre, String descripcion, int dificultadBase,
                             String ambienteMazmorra, String plantillaNombreEnemigo,
                             String plantillaBiografiaEnemigo, String icono, String color,
                             int ventanaCumplimientoHoras, boolean requiereEvidencia) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.dificultadBase = dificultadBase;
        this.ambienteMazmorra = ambienteMazmorra;
        this.plantillaNombreEnemigo = plantillaNombreEnemigo;
        this.plantillaBiografiaEnemigo = plantillaBiografiaEnemigo;
        this.icono = icono;
        this.color = color;
        this.ventanaCumplimientoHoras = ventanaCumplimientoHoras;
        this.requiereEvidencia = requiereEvidencia;
    }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public int getDificultadBase() { return dificultadBase; }
    public String getAmbienteMazmorra() { return ambienteMazmorra; }
    public String getPlantillaNombreEnemigo() { return plantillaNombreEnemigo; }
    public String getPlantillaBiografiaEnemigo() { return plantillaBiografiaEnemigo; }
    public String getIcono() { return icono; }
    public String getColor() { return color; }
    public int getVentanaCumplimientoHoras() { return ventanaCumplimientoHoras; }
    public boolean isRequiereEvidencia() { return requiereEvidencia; }
}
