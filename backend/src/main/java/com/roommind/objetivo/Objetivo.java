package com.roommind.objetivo;

import com.roommind.shared.Enums;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Objetivo personal convertido en mision con un enemigo asociado
 * (epicas HE-03, HE-08 y HE-11).
 *
 * <p>Ciclo de vida: nace en {@code PREPARACION}, donde el jugador cumple tareas
 * y acumula nivel de preparacion. Al llegar la fecha limite pasa a
 * {@code MAZMORRA_DISPONIBLE} y, tras resolver el enfrentamiento, queda
 * {@code SUPERADO} o {@code FALLIDO} con opcion de reintento.</p>
 */
@Entity
@Table(name = "objetivos")
public class Objetivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long usuarioId;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Column(nullable = false, length = 30)
    private String categoriaCodigo;

    /** Dificultad calculada automaticamente al crear el objetivo (HE-03-HU02). */
    @Column(nullable = false, length = 30)
    private String dificultadCodigo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.EstadoObjetivo estado = Enums.EstadoObjetivo.PREPARACION;

    @Column(nullable = false)
    private LocalDate fechaLimite;

    @Column(nullable = false)
    private Instant fechaCreacion = Instant.now();

    /** Borrado logico: la especificacion exige no borrar fisicamente (HE-03-HU04). */
    @Column(nullable = false)
    private boolean eliminado = false;

    // --- Enemigo generado por plantilla de categoria (HE-04-HU04, HE-11-HU03) ---

    @Column(nullable = false, length = 150)
    private String enemigoNombre;

    @Column(nullable = false, length = 800)
    private String enemigoBiografia;

    @Column(nullable = false, length = 150)
    private String ambienteMazmorra;

    // --- Preparacion y mazmorra (HE-08) ---

    /** Nivel de preparacion acumulado, entre 0 y 100. */
    @Column(nullable = false)
    private double nivelPreparacion = 0;

    /** Numero de intentos de mazmorra ya realizados. */
    @Column(nullable = false)
    private int intentos = 0;

    /** Nivel de la montana sagrada en el que se ubica este objetivo (HE-04-HU02). */
    @Column(nullable = false)
    private int nivelMontana = 1;

    /** Coordenadas relativas para el mapa del mundo (HE-04-HU03), no geograficas. */
    @Column(nullable = false)
    private int mapaX = 50;

    @Column(nullable = false)
    private int mapaY = 50;

    protected Objetivo() {
    }

    public Objetivo(Long usuarioId, String titulo, String descripcion, String categoriaCodigo,
                    String dificultadCodigo, LocalDate fechaLimite, String enemigoNombre,
                    String enemigoBiografia, String ambienteMazmorra) {
        this.usuarioId = usuarioId;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.categoriaCodigo = categoriaCodigo;
        this.dificultadCodigo = dificultadCodigo;
        this.fechaLimite = fechaLimite;
        this.enemigoNombre = enemigoNombre;
        this.enemigoBiografia = enemigoBiografia;
        this.ambienteMazmorra = ambienteMazmorra;
        this.fechaCreacion = Instant.now();
    }

    /** Un objetivo solo admite edicion mientras no se haya resuelto su mazmorra. */
    public boolean admiteEdicion() {
        return estado == Enums.EstadoObjetivo.PREPARACION
                || estado == Enums.EstadoObjetivo.MAZMORRA_DISPONIBLE;
    }

    /** Dias que faltan para la fecha limite; negativo si ya vencio. */
    public long diasRestantes(LocalDate hoy) {
        return java.time.temporal.ChronoUnit.DAYS.between(hoy, fechaLimite);
    }

    public void ajustarPreparacion(double delta) {
        this.nivelPreparacion = Math.max(0, Math.min(100, this.nivelPreparacion + delta));
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getCategoriaCodigo() { return categoriaCodigo; }
    public void setCategoriaCodigo(String v) { this.categoriaCodigo = v; }
    public String getDificultadCodigo() { return dificultadCodigo; }
    public void setDificultadCodigo(String v) { this.dificultadCodigo = v; }
    public Enums.EstadoObjetivo getEstado() { return estado; }
    public void setEstado(Enums.EstadoObjetivo estado) { this.estado = estado; }
    public LocalDate getFechaLimite() { return fechaLimite; }
    public void setFechaLimite(LocalDate fechaLimite) { this.fechaLimite = fechaLimite; }
    public Instant getFechaCreacion() { return fechaCreacion; }
    public boolean isEliminado() { return eliminado; }
    public void setEliminado(boolean eliminado) { this.eliminado = eliminado; }
    public String getEnemigoNombre() { return enemigoNombre; }
    public void setEnemigoNombre(String v) { this.enemigoNombre = v; }
    public String getEnemigoBiografia() { return enemigoBiografia; }
    public void setEnemigoBiografia(String v) { this.enemigoBiografia = v; }
    public String getAmbienteMazmorra() { return ambienteMazmorra; }
    public void setAmbienteMazmorra(String v) { this.ambienteMazmorra = v; }
    public double getNivelPreparacion() { return nivelPreparacion; }
    public void setNivelPreparacion(double v) { this.nivelPreparacion = v; }
    public int getIntentos() { return intentos; }
    public void setIntentos(int intentos) { this.intentos = intentos; }
    public int getNivelMontana() { return nivelMontana; }
    public void setNivelMontana(int nivelMontana) { this.nivelMontana = nivelMontana; }
    public int getMapaX() { return mapaX; }
    public void setMapaX(int mapaX) { this.mapaX = mapaX; }
    public int getMapaY() { return mapaY; }
    public void setMapaY(int mapaY) { this.mapaY = mapaY; }
}
