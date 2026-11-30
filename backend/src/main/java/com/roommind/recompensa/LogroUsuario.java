package com.roommind.recompensa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Logro o insignia ya desbloqueada por un jugador (HE-05-HU06). */
@Entity
@Table(name = "logros_usuario")
public class LogroUsuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long usuarioId;

    @Column(nullable = false, length = 40)
    private String logroCodigo;

    @Column(nullable = false)
    private Instant fechaDesbloqueo = Instant.now();

    protected LogroUsuario() {
    }

    public LogroUsuario(Long usuarioId, String logroCodigo) {
        this.usuarioId = usuarioId;
        this.logroCodigo = logroCodigo;
        this.fechaDesbloqueo = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public String getLogroCodigo() { return logroCodigo; }
    public Instant getFechaDesbloqueo() { return fechaDesbloqueo; }
}
