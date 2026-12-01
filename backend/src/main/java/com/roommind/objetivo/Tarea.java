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
 * Tarea en que se desglosa un objetivo (HE-03-HU05, HE-08-HU01).
 *
 * <p>Cada tarea vive dentro de un periodo valido determinado por su
 * periodicidad. Cumplirla dentro de ese periodo otorga experiencia y sube el
 * nivel de preparacion; dejarla vencer lo reduce (HE-08-HU02).</p>
 */
@Entity
@Table(name = "tareas")
public class Tarea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long objetivoId;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.Periodicidad periodicidad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.EstadoTarea estado = Enums.EstadoTarea.PENDIENTE;

    /** Inicio del periodo valido para registrar el cumplimiento. */
    @Column(nullable = false)
    private LocalDate periodoInicio;

    /** Fin del periodo valido; pasada esta fecha la tarea se marca incumplida. */
    @Column(nullable = false)
    private LocalDate periodoFin;

    @Column(nullable = false)
    private int experienciaBase;

    /** Sello de tiempo del servidor, nunca del dispositivo (HE-10-HU02). */
    private Instant fechaCumplimiento;

    @Column(length = 500)
    private String evidencia;

    @Column(length = 350000)
    private String imagenEvidencia;

    /** Si la categoria del objetivo exige nota o evidencia al completar. */
    @Column(nullable = false)
    private boolean requiereEvidencia = false;

    /** Numero de orden de repeticion de la tarea dentro del plan. */
    @Column(nullable = false)
    private int secuencia = 1;

    protected Tarea() {
    }

    public record Periodo(LocalDate inicio, LocalDate fin) {}

    public Tarea(Long objetivoId, String titulo, Enums.Periodicidad periodicidad,
                 Periodo periodo, int experienciaBase,
                 boolean requiereEvidencia, int secuencia) {
        this.objetivoId = objetivoId;
        this.titulo = titulo;
        this.periodicidad = periodicidad;
        this.periodoInicio = periodo.inicio();
        this.periodoFin = periodo.fin();
        this.experienciaBase = experienciaBase;
        this.requiereEvidencia = requiereEvidencia;
        this.secuencia = secuencia;
    }

    /** Indica si la fecha dada cae dentro de la ventana valida de la tarea. */
    public boolean dentroDePeriodo(LocalDate fecha) {
        return !fecha.isBefore(periodoInicio) && !fecha.isAfter(periodoFin);
    }

    public void marcarCumplida(String evidencia) {
        this.estado = Enums.EstadoTarea.CUMPLIDA;
        this.fechaCumplimiento = Instant.now();
        this.evidencia = evidencia;
    }

    public void marcarIncumplida() {
        this.estado = Enums.EstadoTarea.INCUMPLIDA;
    }

    /** Revierte el cumplimiento cuando se confirma un reporte falso (HE-10-HU05). */
    public void revertirCumplimiento() {
        this.estado = Enums.EstadoTarea.INCUMPLIDA;
        this.fechaCumplimiento = null;
    }

    public Long getId() { return id; }
    public Long getObjetivoId() { return objetivoId; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public Enums.Periodicidad getPeriodicidad() { return periodicidad; }
    public Enums.EstadoTarea getEstado() { return estado; }
    public void setEstado(Enums.EstadoTarea estado) { this.estado = estado; }
    public LocalDate getPeriodoInicio() { return periodoInicio; }
    public LocalDate getPeriodoFin() { return periodoFin; }
    public int getExperienciaBase() { return experienciaBase; }
    public Instant getFechaCumplimiento() { return fechaCumplimiento; }
    public String getImagenEvidencia() { return imagenEvidencia; }
    public void adjuntarImagenEvidencia(String imagen) { this.imagenEvidencia = imagen; }
    public String getEvidencia() { return evidencia; }
    public boolean isRequiereEvidencia() { return requiereEvidencia; }
    public int getSecuencia() { return secuencia; }
}
