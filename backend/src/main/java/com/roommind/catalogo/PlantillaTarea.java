package com.roommind.catalogo;

import com.roommind.shared.Enums;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Tarea sugerida para una categoria de objetivo (HE-11-HU02).
 * El usuario puede aceptarla, modificarla o descartarla antes de guardar.
 */
@Entity
@Table(name = "plantillas_tarea")
public class PlantillaTarea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String categoriaCodigo;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.Periodicidad periodicidad;

    /** Experiencia base que otorga la tarea al cumplirse. */
    @Column(nullable = false)
    private int experienciaBase;

    protected PlantillaTarea() {
    }

    public PlantillaTarea(String categoriaCodigo, String titulo,
                          Enums.Periodicidad periodicidad, int experienciaBase) {
        this.categoriaCodigo = categoriaCodigo;
        this.titulo = titulo;
        this.periodicidad = periodicidad;
        this.experienciaBase = experienciaBase;
    }

    public Long getId() { return id; }
    public String getCategoriaCodigo() { return categoriaCodigo; }
    public String getTitulo() { return titulo; }
    public Enums.Periodicidad getPeriodicidad() { return periodicidad; }
    public int getExperienciaBase() { return experienciaBase; }
}
