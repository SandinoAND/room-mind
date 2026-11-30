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

/**
 * Registro de un enfrentamiento en la mazmorra (HE-08-HU05 a HU07).
 *
 * <p>La resolucion se calcula en el backend a partir del nivel de preparacion,
 * el nivel del avatar y los items equipados: no hay combate por turnos manual.
 * Se conserva el historial completo de intentos para no perder el camino
 * recorrido al reintentar.</p>
 */
@Entity
@Table(name = "intentos_mazmorra")
public class IntentoMazmorra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long objetivoId;

    @Column(nullable = false)
    private int numero;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.ResultadoIntento resultado;

    @Column(nullable = false)
    private Instant fechaResolucion = Instant.now();

    /** Parametros congelados en el momento de abrir la mazmorra. */
    @Column(nullable = false)
    private double nivelPreparacion;

    @Column(nullable = false)
    private int nivelAvatar;

    @Column(nullable = false)
    private int bonoItems;

    @Column(nullable = false)
    private int etapasTotales;

    @Column(nullable = false)
    private int etapasSuperadas;

    /** Detalle por etapas, serializado para mostrar la secuencia en el frontend. */
    @Column(nullable = false, length = 2000)
    private String detalleEtapas;

    /** Explicacion de los factores que influyeron en el desenlace (HE-08-HU05 CA-03). */
    @Column(nullable = false, length = 800)
    private String explicacion;

    @Column(nullable = false)
    private int experienciaOtorgada;

    @Column(nullable = false)
    private int experienciaPerdida;

    @Column(length = 40)
    private String fragmentoDesbloqueado;

    @Column(length = 40)
    private String itemObtenido;

    protected IntentoMazmorra() {
    }

    public IntentoMazmorra(Long objetivoId, int numero, Enums.ResultadoIntento resultado,
                           double nivelPreparacion, int nivelAvatar, int bonoItems,
                           int etapasTotales, int etapasSuperadas, String detalleEtapas,
                           String explicacion) {
        this.objetivoId = objetivoId;
        this.numero = numero;
        this.resultado = resultado;
        this.nivelPreparacion = nivelPreparacion;
        this.nivelAvatar = nivelAvatar;
        this.bonoItems = bonoItems;
        this.etapasTotales = etapasTotales;
        this.etapasSuperadas = etapasSuperadas;
        this.detalleEtapas = detalleEtapas;
        this.explicacion = explicacion;
        this.fechaResolucion = Instant.now();
    }

    public Long getId() { return id; }
    public Long getObjetivoId() { return objetivoId; }
    public int getNumero() { return numero; }
    public Enums.ResultadoIntento getResultado() { return resultado; }
    public Instant getFechaResolucion() { return fechaResolucion; }
    public double getNivelPreparacion() { return nivelPreparacion; }
    public int getNivelAvatar() { return nivelAvatar; }
    public int getBonoItems() { return bonoItems; }
    public int getEtapasTotales() { return etapasTotales; }
    public int getEtapasSuperadas() { return etapasSuperadas; }
    public String getDetalleEtapas() { return detalleEtapas; }
    public String getExplicacion() { return explicacion; }
    public int getExperienciaOtorgada() { return experienciaOtorgada; }
    public void setExperienciaOtorgada(int v) { this.experienciaOtorgada = v; }
    public int getExperienciaPerdida() { return experienciaPerdida; }
    public void setExperienciaPerdida(int v) { this.experienciaPerdida = v; }
    public String getFragmentoDesbloqueado() { return fragmentoDesbloqueado; }
    public void setFragmentoDesbloqueado(String v) { this.fragmentoDesbloqueado = v; }
    public String getItemObtenido() { return itemObtenido; }
    public void setItemObtenido(String v) { this.itemObtenido = v; }
}
