package com.roommind.honestidad;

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

/**
 * Marca de sospecha sobre un registro de cumplimiento (epica HE-10).
 *
 * <p>Detectarla no penaliza: la sospecha nace en estado {@code REGISTRADA},
 * pasa a {@code EN_REVISION} cuando se notifica al usuario y solo se
 * {@code CONFIRMADA} si el usuario reconoce el incumplimiento o deja pasar el
 * plazo de respuesta. Asi se evita castigar un falso positivo (HE-10-HU04).</p>
 */
@Entity
@Table(name = "sospechas")
public class Sospecha {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long usuarioId;

    @Column(nullable = false)
    private Long tareaId;

    private Long objetivoId;

    /** Regla de deteccion que se activo. */
    @Column(nullable = false, length = 60)
    private String regla;

    @Column(nullable = false, length = 400)
    private String motivo;

    @Column(nullable = false, length = 600)
    private String evidencia;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.EstadoSospecha estado = Enums.EstadoSospecha.REGISTRADA;

    @Column(nullable = false)
    private Instant fechaDeteccion = Instant.now();

    /** Plazo para responder antes de que la penalizacion se aplique sola. */
    @Column(nullable = false)
    private Instant fechaLimiteRespuesta;

    private Instant fechaResolucion;

    /** Experiencia revertida si el reporte falso se confirma. */
    @Column(nullable = false)
    private int experienciaRevertida = 0;

    @Column(length = 400)
    private String respuestaUsuario;

    protected Sospecha() {
    }

    public Sospecha(Long usuarioId, Long tareaId, Long objetivoId, String regla,
                    String motivo, String evidencia, Instant fechaLimiteRespuesta) {
        this.usuarioId = usuarioId;
        this.tareaId = tareaId;
        this.objetivoId = objetivoId;
        this.regla = regla;
        this.motivo = motivo;
        this.evidencia = evidencia;
        this.fechaLimiteRespuesta = fechaLimiteRespuesta;
        this.fechaDeteccion = Instant.now();
    }

    public void pasarARevision() {
        this.estado = Enums.EstadoSospecha.EN_REVISION;
    }

    public void confirmar(int experienciaRevertida, String respuesta) {
        this.estado = Enums.EstadoSospecha.CONFIRMADA;
        this.experienciaRevertida = experienciaRevertida;
        this.respuestaUsuario = respuesta;
        this.fechaResolucion = Instant.now();
    }

    public void descartar(String respuesta) {
        this.estado = Enums.EstadoSospecha.DESCARTADA;
        this.respuestaUsuario = respuesta;
        this.fechaResolucion = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public Long getTareaId() { return tareaId; }
    public Long getObjetivoId() { return objetivoId; }
    public String getRegla() { return regla; }
    public String getMotivo() { return motivo; }
    public String getEvidencia() { return evidencia; }
    public Enums.EstadoSospecha getEstado() { return estado; }
    public Instant getFechaDeteccion() { return fechaDeteccion; }
    public Instant getFechaLimiteRespuesta() { return fechaLimiteRespuesta; }
    public Instant getFechaResolucion() { return fechaResolucion; }
    public int getExperienciaRevertida() { return experienciaRevertida; }
    public String getRespuestaUsuario() { return respuestaUsuario; }
}
