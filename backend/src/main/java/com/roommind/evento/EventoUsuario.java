package com.roommind.evento;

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
 * Evento especial que le ocurrio a un jugador (epica HE-12).
 * Rechazarlo nunca penaliza; aceptarlo aplica el efecto del catalogo.
 */
@Entity
@Table(name = "eventos_usuario")
public class EventoUsuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long usuarioId;

    @Column(nullable = false, length = 40)
    private String eventoCodigo;

    /** Objetivo en cuya preparacion aparecio el evento. */
    private Long objetivoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.EstadoEvento estado = Enums.EstadoEvento.PENDIENTE;

    @Column(nullable = false)
    private Instant fechaAparicion = Instant.now();

    private Instant fechaRespuesta;

    @Column(length = 400)
    private String resultado;

    protected EventoUsuario() {
    }

    public EventoUsuario(Long usuarioId, String eventoCodigo, Long objetivoId) {
        this.usuarioId = usuarioId;
        this.eventoCodigo = eventoCodigo;
        this.objetivoId = objetivoId;
        this.fechaAparicion = Instant.now();
    }

    public void responder(Enums.EstadoEvento estado, String resultado) {
        this.estado = estado;
        this.resultado = resultado;
        this.fechaRespuesta = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public String getEventoCodigo() { return eventoCodigo; }
    public Long getObjetivoId() { return objetivoId; }
    public Enums.EstadoEvento getEstado() { return estado; }
    public Instant getFechaAparicion() { return fechaAparicion; }
    public Instant getFechaRespuesta() { return fechaRespuesta; }
    public String getResultado() { return resultado; }
}
