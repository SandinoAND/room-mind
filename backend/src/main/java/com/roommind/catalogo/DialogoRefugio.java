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
 * Dialogo de un personaje del refugio, parametrizado por el estado del usuario
 * (HE-09-HU02): buen avance, avance bajo, cerca del plazo o tras una derrota.
 */
@Entity
@Table(name = "dialogos_npc")
public class DialogoRefugio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String personajeCodigo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.EstadoAnimo estado;

    @Column(nullable = false, length = 600)
    private String texto;

    protected DialogoRefugio() {
    }

    public DialogoRefugio(String personajeCodigo, Enums.EstadoAnimo estado, String texto) {
        this.personajeCodigo = personajeCodigo;
        this.estado = estado;
        this.texto = texto;
    }

    public Long getId() { return id; }
    public String getPersonajeCodigo() { return personajeCodigo; }
    public Enums.EstadoAnimo getEstado() { return estado; }
    public String getTexto() { return texto; }
}
