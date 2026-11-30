package com.roommind.avatar;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Registro cronologico de cada nivel alcanzado por el avatar (HE-02-HU05).
 * Permite al jugador valorar el camino recorrido hasta su nivel actual.
 */
@Entity
@Table(name = "historial_avatar")
public class HistorialAvatar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long avatarId;

    @Column(nullable = false)
    private int nivel;

    /** Etapa visual que corresponde a ese nivel. */
    @Column(nullable = false)
    private int etapaVisual;

    @Column(nullable = false, length = 200)
    private String descripcion;

    @Column(nullable = false)
    private Instant fecha = Instant.now();

    protected HistorialAvatar() {
    }

    public HistorialAvatar(Long avatarId, int nivel, int etapaVisual, String descripcion) {
        this.avatarId = avatarId;
        this.nivel = nivel;
        this.etapaVisual = etapaVisual;
        this.descripcion = descripcion;
        this.fecha = Instant.now();
    }

    public Long getId() { return id; }
    public Long getAvatarId() { return avatarId; }
    public int getNivel() { return nivel; }
    public int getEtapaVisual() { return etapaVisual; }
    public String getDescripcion() { return descripcion; }
    public Instant getFecha() { return fecha; }
}
