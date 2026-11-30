package com.roommind.refugio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Registro de un item entregado por un personaje del refugio (HE-09-HU03).
 * Sirve para aplicar el limite de entregas por periodo y evitar acumulacion
 * ilimitada de items.
 */
@Entity
@Table(name = "entregas_refugio")
public class EntregaRefugio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long usuarioId;

    @Column(nullable = false, length = 40)
    private String personajeCodigo;

    @Column(nullable = false, length = 40)
    private String itemCodigo;

    @Column(nullable = false)
    private Instant fecha = Instant.now();

    protected EntregaRefugio() {
    }

    public EntregaRefugio(Long usuarioId, String personajeCodigo, String itemCodigo) {
        this.usuarioId = usuarioId;
        this.personajeCodigo = personajeCodigo;
        this.itemCodigo = itemCodigo;
        this.fecha = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public String getPersonajeCodigo() { return personajeCodigo; }
    public String getItemCodigo() { return itemCodigo; }
    public Instant getFecha() { return fecha; }
}
