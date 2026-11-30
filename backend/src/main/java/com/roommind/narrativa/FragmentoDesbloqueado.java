package com.roommind.narrativa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Fragmento de historia que un jugador ya revelo (HE-04-HU01).
 * La biblioteca de fragmentos permite releer cualquiera de ellos.
 */
@Entity
@Table(name = "fragmentos_usuario")
public class FragmentoDesbloqueado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long usuarioId;

    @Column(nullable = false, length = 40)
    private String loreCodigo;

    /** Objetivo cuya victoria desbloqueo el fragmento. */
    private Long objetivoId;

    @Column(nullable = false)
    private Instant fechaDesbloqueo = Instant.now();

    protected FragmentoDesbloqueado() {
    }

    public FragmentoDesbloqueado(Long usuarioId, String loreCodigo, Long objetivoId) {
        this.usuarioId = usuarioId;
        this.loreCodigo = loreCodigo;
        this.objetivoId = objetivoId;
        this.fechaDesbloqueo = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public String getLoreCodigo() { return loreCodigo; }
    public Long getObjetivoId() { return objetivoId; }
    public Instant getFechaDesbloqueo() { return fechaDesbloqueo; }
}
