package com.roommind.catalogo;

import com.roommind.shared.Enums;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Catalogo de items que el jugador puede obtener como recompensa
 * (HE-05-HU03) o por mano de los personajes del refugio (HE-09-HU03).
 */
@Entity
@Table(name = "items")
public class ItemCatalogo {

    @Id
    @Column(length = 40)
    private String codigo;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false, length = 400)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.TipoItem tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.Rareza rareza;

    @Column(nullable = false, length = 10)
    private String icono;

    /** Puntos que el item aporta a la resolucion de la mazmorra si esta equipado. */
    @Column(nullable = false)
    private int bonoMazmorra;

    /** Dificultad minima de mision que puede otorgar este item. */
    @Column(length = 30)
    private String dificultadMinima;

    protected ItemCatalogo() {
    }

    public ItemCatalogo(String codigo, String nombre, String descripcion, Enums.TipoItem tipo,
                        Enums.Rareza rareza, String icono, int bonoMazmorra, String dificultadMinima) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.tipo = tipo;
        this.rareza = rareza;
        this.icono = icono;
        this.bonoMazmorra = bonoMazmorra;
        this.dificultadMinima = dificultadMinima;
    }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public Enums.TipoItem getTipo() { return tipo; }
    public Enums.Rareza getRareza() { return rareza; }
    public String getIcono() { return icono; }
    public int getBonoMazmorra() { return bonoMazmorra; }
    public String getDificultadMinima() { return dificultadMinima; }
}
