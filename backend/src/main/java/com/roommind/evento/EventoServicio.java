package com.roommind.evento;

import java.util.Objects;

import com.roommind.catalogo.EventoCatalogo;
import com.roommind.catalogo.EventoCatalogoRepositorio;
import com.roommind.objetivo.Objetivo;
import com.roommind.objetivo.ObjetivoRepositorio;
import com.roommind.progreso.NotificacionServicio;
import com.roommind.recompensa.RecompensaServicio;
import com.roommind.shared.ApiException;
import com.roommind.shared.Enums;
import com.roommind.usuario.UsuarioRepositorio;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Eventos especiales inesperados durante la preparacion (epica HE-12).
 *
 * <p>La aparicion es aleatoria pero controlada: cada evento tiene su
 * probabilidad y un minimo de dias entre apariciones, y existe un tope global
 * por periodo para que la experiencia no se vuelva ruido.</p>
 */
@Service
public class EventoServicio {

    /** Maximo de eventos que puede recibir un jugador en una semana. */
    private static final int MAX_EVENTOS_POR_SEMANA = 3;

    private final EventoCatalogoRepositorio catalogo;
    private final EventoUsuarioRepositorio eventos;
    private final ObjetivoRepositorio objetivos;
    private final UsuarioRepositorio usuarios;
    private final RecompensaServicio recompensas;
    private final NotificacionServicio notificaciones;
    private final Random aleatorio = new Random();

    public EventoServicio(EventoCatalogoRepositorio catalogo, EventoUsuarioRepositorio eventos,
                          ObjetivoRepositorio objetivos, UsuarioRepositorio usuarios,
                          RecompensaServicio recompensas, NotificacionServicio notificaciones) {
        this.catalogo = catalogo;
        this.eventos = eventos;
        this.objetivos = objetivos;
        this.usuarios = usuarios;
        this.recompensas = recompensas;
        this.notificaciones = notificaciones;
    }

    /**
     * Evalua si aparece un evento para el jugador (HE-12-HU01).
     * Se invoca cuando el jugador entra al panel principal.
     *
     * @return el evento pendiente, o vacio si no corresponde ninguno.
     */
    @Transactional
    public Optional<Map<String, Object>> evaluarAparicion(Long usuarioId) {
        // Si ya tiene un evento sin responder, se le muestra ese.
        List<EventoUsuario> pendientes = eventos.findByUsuarioIdAndEstado(usuarioId,
                Enums.EstadoEvento.PENDIENTE);
        if (!pendientes.isEmpty()) {
            return Optional.of(vista(pendientes.get(0)));
        }

        List<Objetivo> enPreparacion = objetivos.findByUsuarioIdAndEstadoAndEliminadoFalse(
                usuarioId, Enums.EstadoObjetivo.PREPARACION);
        if (enPreparacion.isEmpty()) {
            return Optional.empty();
        }

        // Tope global por periodo.
        Instant haceUnaSemana = Instant.now().minus(7, ChronoUnit.DAYS);
        if (eventos.countByUsuarioIdAndFechaAparicionAfter(usuarioId, haceUnaSemana)
                >= MAX_EVENTOS_POR_SEMANA) {
            return Optional.empty();
        }

        List<EventoCatalogo> candidatos = new ArrayList<>();
        for (EventoCatalogo evento : catalogo.findAll()) {
            Instant desde = Instant.now().minus(evento.getDiasEntreApariciones(), ChronoUnit.DAYS);
            boolean reciente = !eventos.findByUsuarioIdAndEventoCodigoAndFechaAparicionAfter(
                    usuarioId, evento.getCodigo(), desde).isEmpty();
            if (!reciente && aleatorio.nextInt(100) < evento.getProbabilidad()) {
                candidatos.add(evento);
            }
        }
        if (candidatos.isEmpty()) {
            return Optional.empty();
        }

        EventoCatalogo elegido = candidatos.get(aleatorio.nextInt(candidatos.size()));
        EventoUsuario registro = new EventoUsuario(usuarioId, elegido.getCodigo(),
                enPreparacion.get(0).getId());
        eventos.save(registro);

        usuarios.findById(Objects.requireNonNull(usuarioId)).ifPresent(usuario ->
                notificaciones.crear(usuario, Enums.TipoNotificacion.EVENTO,
                        elegido.getNombre(), elegido.getDescripcion(), elegido.getSprite()));

        return Optional.of(vista(registro));
    }

    /**
     * El jugador responde al evento (HE-12-HU02).
     * Aceptar aplica el efecto; rechazar no aplica ninguna penalizacion.
     */
    @Transactional
    public Map<String, Object> responder(Long usuarioId, Long eventoId, boolean participa) {
        EventoUsuario registro = eventos.findByIdAndUsuarioId(eventoId, usuarioId)
                .orElseThrow(() -> ApiException.noEncontrado("El evento"));
        if (registro.getEstado() != Enums.EstadoEvento.PENDIENTE) {
            throw ApiException.conflicto("Este evento ya fue respondido", "estado");
        }
        EventoCatalogo definicion = catalogo.findById(Objects.requireNonNull(registro.getEventoCodigo()))
                .orElseThrow(() -> ApiException.noEncontrado("La definicion del evento"));

        Map<String, Object> salida = new LinkedHashMap<>();
        if (!participa) {
            // CA-02: rechazo sin penalizacion.
            registro.responder(Enums.EstadoEvento.RECHAZADO,
                    "Decidiste seguir tu camino sin participar.");
            eventos.save(registro);
            salida.put("participo", false);
            salida.put("mensaje", "Rodeaste el evento. No se aplico ninguna penalizacion.");
            return salida;
        }

        String resultado;
        RecompensaServicio.Entrega entrega = null;
        switch (definicion.getTipoEfecto()) {
            case BONO_EXPERIENCIA -> {
                entrega = recompensas.otorgar(usuarioId, definicion.getValorEfecto(), List.of(),
                        Enums.OrigenItem.EVENTO, definicion.getNombre());
                resultado = "Obtuviste " + entrega.experiencia() + " de experiencia extra.";
            }
            case ENTREGA_ITEM -> {
                entrega = recompensas.otorgar(usuarioId, 0,
                        List.of(definicion.getItemEntrega()), Enums.OrigenItem.EVENTO,
                        definicion.getNombre());
                resultado = "Recibiste un item: " + definicion.getItemEntrega() + ".";
            }
            case RETO_TEMPORAL -> {
                // El reto entrega su recompensa al aceptarlo y exige sostener el
                // ritmo: si el jugador falla sus siguientes tareas, la pierde por
                // el camino normal de incumplimiento.
                entrega = recompensas.otorgar(usuarioId, definicion.getValorEfecto(), List.of(),
                        Enums.OrigenItem.EVENTO, definicion.getNombre() + " (reto aceptado)");
                resultado = "Aceptaste el reto y ganaste " + entrega.experiencia()
                        + " de experiencia. Sostener el ritmo ahora depende de ti.";
            }
            default -> resultado = "El evento se cerro sin efecto.";
        }

        registro.responder(Enums.EstadoEvento.ACEPTADO, resultado);
        eventos.save(registro);

        salida.put("participo", true);
        salida.put("resultado", resultado);
        salida.put("entrega", entrega);
        salida.put("mensaje", resultado);
        return salida;
    }

    /** Historial cronologico de eventos (HE-12-HU03). */
    public List<Map<String, Object>> historial(Long usuarioId) {
        return eventos.findByUsuarioIdOrderByFechaAparicionDesc(usuarioId).stream()
                .map(this::vista).toList();
    }

    private Map<String, Object> vista(EventoUsuario registro) {
        Optional<EventoCatalogo> definicion = catalogo.findById(Objects.requireNonNull(registro.getEventoCodigo()));
        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("id", registro.getId());
        salida.put("codigo", registro.getEventoCodigo());
        salida.put("nombre", definicion.map(valor -> valor.getNombre())
                .orElse(registro.getEventoCodigo()));
        salida.put("descripcion", definicion.map(valor -> valor.getDescripcion()).orElse(""));
        salida.put("sprite", definicion.map(valor -> valor.getSprite()).orElse("?"));
        salida.put("tipoEfecto", definicion.map(valor -> valor.getTipoEfecto()).orElse(null));
        salida.put("estado", registro.getEstado());
        salida.put("fechaAparicion", registro.getFechaAparicion());
        salida.put("fechaRespuesta", registro.getFechaRespuesta());
        salida.put("resultado", registro.getResultado());
        salida.put("objetivoId", registro.getObjetivoId());
        return salida;
    }
}
