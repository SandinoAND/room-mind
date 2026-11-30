package com.roommind.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Clase o arquetipo que el jugador elige para su avatar (HE-02-HU02).
 * Catalogo parametrizable: el equipo puede agregar clases sin tocar el codigo.
 */
@Entity
@Table(name = "clases_avatar")
public class ClaseAvatar {

    @Id
    @Column(length = 30)
    private String codigo;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false, length = 400)
    private String descripcion;

    /** Bono porcentual que la clase aporta al nivel de preparacion en la mazmorra. */
    @Column(nullable = false)
    private int bonoPreparacion;

    /** Paleta o estilo visual con el que el frontend dibuja el avatar. */
    @Column(nullable = false, length = 30)
    private String estiloVisual;

    @Column(nullable = false, length = 10)
    private String icono;

    protected ClaseAvatar() {
    }

    public ClaseAvatar(String codigo, String nombre, String descripcion,
                       int bonoPreparacion, String estiloVisual, String icono) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.bonoPreparacion = bonoPreparacion;
        this.estiloVisual = estiloVisual;
        this.icono = icono;
    }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public int getBonoPreparacion() { return bonoPreparacion; }
    public String getEstiloVisual() { return estiloVisual; }
    public String getIcono() { return icono; }
}
