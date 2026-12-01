package com.roommind.refugio;

import java.util.Objects;

import com.roommind.catalogo.Caido;
import com.roommind.catalogo.CaidoRepositorio;
import com.roommind.catalogo.DialogoRefugio;
import com.roommind.catalogo.DialogoRefugioRepositorio;
import com.roommind.catalogo.PersonajeRefugio;
import com.roommind.catalogo.PersonajeRefugioRepositorio;
import com.roommind.objetivo.Objetivo;
import com.roommind.objetivo.ObjetivoRepositorio;
import com.roommind.objetivo.TareaServicio;
import com.roommind.recompensa.RecompensaServicio;
import com.roommind.shared.ApiException;
import com.roommind.shared.Enums;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * El refugio a media ladera: personajes de apoyo, dialogos coherentes con el
 * avance real y entrega de items con limite por periodo (epica HE-09).
 */
@Service
public class RefugioServicio {

    private final PersonajeRefugioRepositorio personajes;
    private final DialogoRefugioRepositorio dialogos;
    private final CaidoRepositorio caidos;
    private final EntregaRefugioRepositorio entregas;
    private final ObjetivoRepositorio objetivos;
    private final TareaServicio tareaServicio;
    private final RecompensaServicio recompensas;

    public RefugioServicio(PersonajeRefugioRepositorio personajes,
                           DialogoRefugioRepositorio dialogos, CaidoRepositorio caidos,
                           EntregaRefugioRepositorio entregas, ObjetivoRepositorio objetivos,
                           TareaServicio tareaServicio, RecompensaServicio recompensas) {
        this.personajes = personajes;
        this.dialogos = dialogos;
        this.caidos = caidos;
        this.entregas = entregas;
        this.objetivos = objetivos;
        this.tareaServicio = tareaServicio;
        this.recompensas = recompensas;
    }

    /**
     * Escena del refugio (HE-09-HU01).
     * Solo esta disponible si el jugador tiene al menos un objetivo en
     * fase de preparacion.
     */
    public Map<String, Object> escena(Long usuarioId) {
        List<Objetivo> enPreparacion = objetivos.findByUsuarioIdAndEstadoAndEliminadoFalse(
                usuarioId, Enums.EstadoObjetivo.PREPARACION);
        boolean disponible = !enPreparacion.isEmpty();

        int racha = tareaServicio.calcularRacha(usuarioId);
        Enums.EstadoAnimo animo = determinarAnimo(usuarioId, enPreparacion);

        List<Map<String, Object>> habitantes = new ArrayList<>();
        for (PersonajeRefugio personaje : personajes.findAll()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("codigo", personaje.getCodigo());
            item.put("nombre", personaje.getNombre());
            item.put("rol", personaje.getRol());
            item.put("descripcion", personaje.getDescripcion());
            item.put("sprite", personaje.getSprite());
            item.put("rachaRequerida", personaje.getRachaRequerida());
            item.put("itemEntrega", personaje.getItemEntrega());
            item.put("cumpleCondicion", racha >= personaje.getRachaRequerida());
            item.put("diasParaProximaEntrega", diasParaProximaEntrega(usuarioId, personaje));
            habitantes.add(item);
        }

        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("disponible", disponible);
        salida.put("mensaje", disponible
                ? "El fuego esta encendido. Hay gente dentro que subio antes que tu."
                : "El refugio solo abre sus puertas mientras tengas un objetivo en fase de "
                        + "preparacion. Crea uno y vuelve.");
        salida.put("animo", animo);
        salida.put("racha", racha);
        salida.put("objetivosEnPreparacion", enPreparacion.size());
        salida.put("personajes", habitantes);
        return salida;
    }

    /**
     * Conversacion con un personaje (HE-09-HU02).
     * El dialogo corresponde al avance real del jugador y, si vuelve a hablar
     * con el mismo personaje, recibe uno distinto del conjunto disponible.
     */
    @Transactional
    public Map<String, Object> conversar(Long usuarioId, String personajeCodigo) {
        PersonajeRefugio personaje = personajes.findById(Objects.requireNonNull(personajeCodigo))
                .orElseThrow(() -> ApiException.noEncontrado("El personaje"));

        List<Objetivo> enPreparacion = objetivos.findByUsuarioIdAndEstadoAndEliminadoFalse(
                usuarioId, Enums.EstadoObjetivo.PREPARACION);
        Enums.EstadoAnimo animo = determinarAnimo(usuarioId, enPreparacion);
        int racha = tareaServicio.calcularRacha(usuarioId);

        List<DialogoRefugio> disponibles =
                dialogos.findByPersonajeCodigoAndEstado(personajeCodigo, animo);
        if (disponibles.isEmpty()) {
            disponibles = dialogos.findByPersonajeCodigoAndEstado(personajeCodigo,
                    Enums.EstadoAnimo.BUEN_AVANCE);
        }

        String texto = disponibles.isEmpty()
                ? "El personaje te mira y asiente en silencio."
                // Varia el dialogo segun la hora, para que no repita el mismo siempre.
                : disponibles.get((int) (Instant.now().getEpochSecond() / 60
                        % disponibles.size())).getTexto();

        // Retroalimentacion concreta sobre el nivel de preparacion.
        String retroalimentacion = enPreparacion.isEmpty() ? null
                : "Tu preparacion de '" + enPreparacion.get(0).getTitulo() + "' va en "
                        + (int) Math.round(enPreparacion.get(0).getNivelPreparacion())
                        + "/100.";

        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("personaje", personaje.getNombre());
        salida.put("sprite", personaje.getSprite());
        salida.put("animo", animo);
        salida.put("dialogo", texto);
        salida.put("retroalimentacion", retroalimentacion);
        salida.put("racha", racha);

        // HE-09-HU03: entrega de item si cumple la condicion y el periodo lo permite.
        Map<String, Object> entrega = intentarEntrega(usuarioId, personaje, racha);
        salida.put("entrega", entrega);
        return salida;
    }

    /** Intenta entregar el item del personaje respetando el limite por periodo. */
    private Map<String, Object> intentarEntrega(Long usuarioId, PersonajeRefugio personaje,
                                                int racha) {
        Map<String, Object> resultado = new LinkedHashMap<>();
        if (personaje.getItemEntrega() == null) {
            resultado.put("entregado", false);
            resultado.put("motivo", "Este personaje no entrega items.");
            return resultado;
        }
        if (racha < personaje.getRachaRequerida()) {
            resultado.put("entregado", false);
            resultado.put("motivo", "Necesitas una racha de " + personaje.getRachaRequerida()
                    + " tareas cumplidas para que " + personaje.getNombre()
                    + " te entregue algo. Llevas " + racha + ".");
            return resultado;
        }
        long dias = diasParaProximaEntrega(usuarioId, personaje);
        if (dias > 0) {
            // CA-02: limite de entregas por periodo.
            resultado.put("entregado", false);
            resultado.put("motivo", "Ya recibiste el item maximo permitido en el periodo. "
                    + "Podras recibir el siguiente en " + dias
                    + (dias == 1 ? " dia." : " dias."));
            return resultado;
        }

        recompensas.entregarItem(usuarioId, personaje.getItemEntrega(),
                Enums.OrigenItem.REFUGIO, "Entregado por " + personaje.getNombre());
        entregas.save(new EntregaRefugio(usuarioId, personaje.getCodigo(),
                personaje.getItemEntrega()));

        resultado.put("entregado", true);
        resultado.put("itemCodigo", personaje.getItemEntrega());
        resultado.put("motivo", personaje.getNombre() + " te entrega algo que ya no necesita.");
        return resultado;
    }

    /** Galeria de los personajes que cayeron en la montana (HE-09-HU04). */
    public List<Caido> caidos() {
        return caidos.findAll();
    }

    // ------------------------------------------------------------------
    // Apoyo
    // ------------------------------------------------------------------

    /** Deduce el animo del jugador a partir de su avance y sus plazos. */
    private Enums.EstadoAnimo determinarAnimo(Long usuarioId, List<Objetivo> enPreparacion) {
        boolean hayFallidos = !objetivos.findByUsuarioIdAndEstadoAndEliminadoFalse(
                usuarioId, Enums.EstadoObjetivo.FALLIDO).isEmpty();
        if (hayFallidos && enPreparacion.isEmpty()) {
            return Enums.EstadoAnimo.TRAS_DERROTA;
        }
        if (enPreparacion.isEmpty()) {
            return Enums.EstadoAnimo.AVANCE_BAJO;
        }

        LocalDate hoy = LocalDate.now();
        boolean cercaDelPlazo = enPreparacion.stream()
                .anyMatch(o -> o.diasRestantes(hoy) <= 3);
        if (cercaDelPlazo) {
            return Enums.EstadoAnimo.CERCA_DEL_PLAZO;
        }

        double promedio = enPreparacion.stream()
                .mapToDouble(valor -> valor.getNivelPreparacion()).average().orElse(0);
        if (promedio >= 50) {
            return Enums.EstadoAnimo.BUEN_AVANCE;
        }
        if (hayFallidos) {
            return Enums.EstadoAnimo.TRAS_DERROTA;
        }
        return Enums.EstadoAnimo.AVANCE_BAJO;
    }

    /** Dias que faltan para que el personaje pueda volver a entregar un item. */
    private long diasParaProximaEntrega(Long usuarioId, PersonajeRefugio personaje) {
        Optional<EntregaRefugio> ultima = entregas
                .findByUsuarioIdAndPersonajeCodigoOrderByFechaDesc(usuarioId,
                        personaje.getCodigo()).stream().findFirst();
        if (ultima.isEmpty()) {
            return 0;
        }
        long transcurridos = ChronoUnit.DAYS.between(ultima.get().getFecha(), Instant.now());
        return Math.max(0, personaje.getDiasEntreEntregas() - transcurridos);
    }
}
