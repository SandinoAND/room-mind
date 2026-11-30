package com.roommind.recompensa;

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
 * Item que el jugador tiene en su inventario (HE-05-HU04).
 * Guarda el origen y la mision que lo otorgo, como exige el criterio de
 * aceptacion de la historia.
 */
@Entity
@Table(name = "inventario")
public class ItemInventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long usuarioId;

    @Column(nullable = false, length = 40)
    private String itemCodigo;

    @Column(nullable = false)
    private int cantidad = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.OrigenItem origen;

    /** Texto que explica de donde vino el item (nombre de la mision o del NPC). */
    @Column(nullable = false, length = 200)
    private String detalleOrigen;

    /** Items equipados aportan su bono a la resolucion de la mazmorra. */
    @Column(nullable = false)
    private boolean equipado = false;

    @Column(nullable = false)
    private Instant fechaObtencion = Instant.now();

    protected ItemInventario() {
    }

    public ItemInventario(Long usuarioId, String itemCodigo, Enums.OrigenItem origen,
                          String detalleOrigen) {
        this.usuarioId = usuarioId;
        this.itemCodigo = itemCodigo;
        this.origen = origen;
        this.detalleOrigen = detalleOrigen;
        this.fechaObtencion = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public String getItemCodigo() { return itemCodigo; }
    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
    public Enums.OrigenItem getOrigen() { return origen; }
    public String getDetalleOrigen() { return detalleOrigen; }
    public boolean isEquipado() { return equipado; }
    public void setEquipado(boolean equipado) { this.equipado = equipado; }
    public Instant getFechaObtencion() { return fechaObtencion; }
}
