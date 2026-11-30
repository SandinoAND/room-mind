package com.roommind.avatar;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Avatar del jugador y su progresion (epica HE-02).
 *
 * <p>El avatar es la representacion tangible del esfuerzo: acumula experiencia,
 * sube de nivel y cambia de apariencia al alcanzar los niveles configurados
 * como hito de evolucion.</p>
 */
@Entity
@Table(name = "avatares")
public class Avatar {

    /** Experiencia base que exige el primer nivel; crece de forma progresiva. */
    private static final int EXPERIENCIA_BASE_NIVEL = 100;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long usuarioId;

    @Column(nullable = false, length = 60)
    private String nombre;

    /** Codigo de la clase elegida (guerrero, mago, explorador...). */
    @Column(nullable = false, length = 30)
    private String claseCodigo;

    @Column(nullable = false)
    private int nivel = 1;

    @Column(nullable = false)
    private int experiencia = 0;

    // --- Apariencia (HE-02-HU01) ---

    @Column(nullable = false, length = 20)
    private String tonoPiel;

    @Column(nullable = false, length = 20)
    private String colorCabello;

    @Column(nullable = false, length = 20)
    private String colorOjos;

    @Column(nullable = false, length = 20)
    private String rasgo;

    /** Etapa visual actual, derivada del nivel y la tabla de evolucion. */
    @Column(nullable = false)
    private int etapaVisual = 1;

    @Column(nullable = false)
    private Instant fechaCreacion = Instant.now();

    protected Avatar() {
    }

    public Avatar(Long usuarioId, String nombre, String claseCodigo, String tonoPiel,
                  String colorCabello, String colorOjos, String rasgo) {
        this.usuarioId = usuarioId;
        this.nombre = nombre;
        this.claseCodigo = claseCodigo;
        this.tonoPiel = tonoPiel;
        this.colorCabello = colorCabello;
        this.colorOjos = colorOjos;
        this.rasgo = rasgo;
        this.fechaCreacion = Instant.now();
    }

    /** Experiencia total acumulada que exige alcanzar el nivel indicado. */
    public static int experienciaParaNivel(int nivel) {
        if (nivel <= 1) {
            return 0;
        }
        // Progresion cuadratica suave: cada nivel cuesta un poco mas que el anterior.
        int n = nivel - 1;
        return EXPERIENCIA_BASE_NIVEL * n * (n + 1) / 2;
    }

    /** Experiencia que falta dentro del nivel actual para subir al siguiente. */
    public int experienciaRestante() {
        return Math.max(0, experienciaParaNivel(nivel + 1) - experiencia);
    }

    /** Porcentaje de avance dentro del nivel actual, entre 0 y 100. */
    public int porcentajeNivel() {
        int piso = experienciaParaNivel(nivel);
        int techo = experienciaParaNivel(nivel + 1);
        if (techo <= piso) {
            return 100;
        }
        return (int) Math.round((experiencia - piso) * 100.0 / (techo - piso));
    }

    /**
     * Suma experiencia y recalcula el nivel.
     *
     * @return el numero de niveles ganados con esta suma.
     */
    public int sumarExperiencia(int puntos) {
        int nivelAnterior = nivel;
        experiencia = Math.max(0, experiencia + puntos);
        while (experiencia >= experienciaParaNivel(nivel + 1)) {
            nivel++;
        }
        while (nivel > 1 && experiencia < experienciaParaNivel(nivel)) {
            nivel--;
        }
        return nivel - nivelAnterior;
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getClaseCodigo() { return claseCodigo; }
    public void setClaseCodigo(String claseCodigo) { this.claseCodigo = claseCodigo; }
    public int getNivel() { return nivel; }
    public int getExperiencia() { return experiencia; }
    public String getTonoPiel() { return tonoPiel; }
    public void setTonoPiel(String v) { this.tonoPiel = v; }
    public String getColorCabello() { return colorCabello; }
    public void setColorCabello(String v) { this.colorCabello = v; }
    public String getColorOjos() { return colorOjos; }
    public void setColorOjos(String v) { this.colorOjos = v; }
    public String getRasgo() { return rasgo; }
    public void setRasgo(String v) { this.rasgo = v; }
    public int getEtapaVisual() { return etapaVisual; }
    public void setEtapaVisual(int etapaVisual) { this.etapaVisual = etapaVisual; }
    public Instant getFechaCreacion() { return fechaCreacion; }
}
