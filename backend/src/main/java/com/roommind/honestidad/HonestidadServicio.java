package com.roommind.honestidad;

import java.util.Objects;

import com.roommind.catalogo.CategoriaObjetivo;
import com.roommind.catalogo.CategoriaObjetivoRepositorio;
import com.roommind.objetivo.Objetivo;
import com.roommind.objetivo.ObjetivoRepositorio;
import com.roommind.objetivo.Tarea;
import com.roommind.objetivo.TareaRepositorio;
import com.roommind.progreso.NotificacionServicio;
import com.roommind.recompensa.RecompensaServicio;
import com.roommind.shared.ApiException;
import com.roommind.shared.Enums;
import com.roommind.usuario.Usuario;
import com.roommind.usuario.UsuarioRepositorio;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de honestidad y evento del dios de las mentiras (epica HE-10).
 *
 * <p>El sistema no castiga al detectar: registra una marca de sospecha con su
 * motivo y su evidencia, notifica al usuario y le da un plazo para confirmar o
 * corregir su registro. Solo si el usuario reconoce el incumplimiento o deja
 * vencer el plazo se dispara el evento del dios de las mentiras, que revierte
 * exactamente lo que se obtuvo de mas.</p>
 */
@Service
public class HonestidadServicio {

    /** Minutos minimos entre dos registros de cumplimiento del mismo objetivo. */
    private static final int MINUTOS_MINIMOS_ENTRE_REGISTROS = 2;

    /** Cuantos cumplimientos muy seguidos disparan la regla de rafaga. */
    private static final int LIMITE_RAFAGA = 3;

    /** Ventana en segundos para considerar que varios registros fueron una rafaga. */
    private static final int SEGUNDOS_RAFAGA = 60;

    /** Horas que tiene el usuario para responder antes de que se aplique el castigo. */
    private static final int HORAS_PLAZO_REVISION = 48;

    /** Tareas honestas que exige la redencion tras una penalizacion. */
    private static final int TAREAS_REDENCION = 3;

    private final SospechaRepositorio sospechas;
    private final TareaRepositorio tareas;
    private final ObjetivoRepositorio objetivos;
    private final UsuarioRepositorio usuarios;
    private final CategoriaObjetivoRepositorio categorias;
    private final RecompensaServicio recompensas;
    private final NotificacionServicio notificaciones;

    public HonestidadServicio(SospechaRepositorio sospechas, TareaRepositorio tareas,
                              ObjetivoRepositorio objetivos, UsuarioRepositorio usuarios,
                              CategoriaObjetivoRepositorio categorias,
                              RecompensaServicio recompensas,
                              NotificacionServicio notificaciones) {
        this.sospechas = sospechas;
        this.tareas = tareas;
        this.objetivos = objetivos;
        this.usuarios = usuarios;
        this.categorias = categorias;
        this.recompensas = recompensas;
        this.notificaciones = notificaciones;
    }

    // ------------------------------------------------------------------
    // HE-10-HU01: requisitos conocidos de antemano
    // ------------------------------------------------------------------

    /**
     * Requisitos que el usuario debe satisfacer para dar una tarea por cumplida.
     * Se consultan antes de registrar nada, para que nunca sean una sorpresa.
     */
    public Map<String, Object> requisitos(Tarea tarea, Objetivo objetivo) {
        Optional<CategoriaObjetivo> categoria = categorias.findById(Objects.requireNonNull(objetivo.getCategoriaCodigo()));
        List<String> lista = new ArrayList<>();
        lista.add("Registrar el cumplimiento dentro del periodo valido: del "
                + tarea.getPeriodoInicio() + " al " + tarea.getPeriodoFin() + ".");
        lista.add("Confirmar de forma explicita que la tarea quedo hecha.");
        if (tarea.isRequiereEvidencia()) {
            lista.add("Adjuntar una nota corta describiendo que hiciste "
                    + "(obligatorio en esta categoria).");
        } else {
            lista.add("Puedes agregar una nota de respaldo, aunque no es obligatoria.");
        }
        lista.add("Dejar al menos " + MINUTOS_MINIMOS_ENTRE_REGISTROS
                + " minutos entre un registro y el siguiente del mismo objetivo.");

        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("tareaId", tarea.getId());
        salida.put("titulo", tarea.getTitulo());
        salida.put("requisitos", lista);
        salida.put("requiereEvidencia", tarea.isRequiereEvidencia());
        salida.put("dentroDePeriodo", tarea.dentroDePeriodo(LocalDate.now()));
        salida.put("ventanaHoras", categoria.map(valor -> valor.getVentanaCumplimientoHoras())
                .orElse(24));
        salida.put("experiencia", tarea.getExperienciaBase());
        salida.put("advertencia", "Si el sistema detecta un patron sospechoso no te castiga de "
                + "inmediato: te avisa y te deja revisar tu registro antes de aplicar "
                + "cualquier consecuencia.");
        return salida;
    }

    // ------------------------------------------------------------------
    // HE-10-HU02: validacion del registro
    // ------------------------------------------------------------------

    /**
     * Valida que el cumplimiento sea aceptable. Lanza excepcion con el motivo
     * concreto cuando no lo es.
     */
    public void validarCumplimiento(Tarea tarea, Objetivo objetivo, String evidencia) {
        // CA-02: fuera de la ventana valida no hay recompensa.
        if (!tarea.dentroDePeriodo(LocalDate.now())) {
            throw ApiException.conflicto(
                    "Esta tarea esta fuera de su periodo valido (del "
                            + tarea.getPeriodoInicio() + " al " + tarea.getPeriodoFin()
                            + "), por lo que no otorga recompensa.", "periodo");
        }
        if (tarea.getEstado() == Enums.EstadoTarea.CUMPLIDA) {
            throw ApiException.conflicto("Esta tarea ya fue registrada como cumplida", "estado");
        }
        if (tarea.isRequiereEvidencia() && (evidencia == null || evidencia.isBlank())) {
            throw ApiException.invalido(
                    "Esta categoria exige una nota o evidencia para dar la tarea por cumplida",
                    "evidencia");
        }
        // Tiempo minimo entre registros del mismo objetivo.
        Instant limite = Instant.now().minus(MINUTOS_MINIMOS_ENTRE_REGISTROS, ChronoUnit.MINUTES);
        List<Tarea> recientes = tareas.findByObjetivoIdAndFechaCumplimientoAfter(
                objetivo.getId(), limite);
        if (!recientes.isEmpty()) {
            throw ApiException.conflicto(
                    "Acabas de registrar otra tarea de este objetivo. Espera unos minutos "
                            + "antes de registrar la siguiente.", "frecuencia");
        }
    }

    // ------------------------------------------------------------------
    // HE-10-HU03: deteccion de patrones sospechosos
    // ------------------------------------------------------------------

    /**
     * Evalua el registro recien aceptado contra las reglas de deteccion.
     * Si alguna se activa, crea una marca de sospecha sin penalizar todavia.
     *
     * @return la sospecha creada, o vacio si el registro no levanta sospechas.
     */
    @Transactional
    public Optional<Sospecha> detectar(Usuario usuario, Tarea tarea, Objetivo objetivo) {
        String regla = null;
        String motivo = null;
        String evidencia = null;

        // Regla 1: varias tareas marcadas en pocos segundos.
        List<Tarea> rafaga = tareas.findByObjetivoIdAndFechaCumplimientoAfter(
                objetivo.getId(), Instant.now().minusSeconds(SEGUNDOS_RAFAGA));
        if (rafaga.size() >= LIMITE_RAFAGA) {
            regla = "RAFAGA_DE_REGISTROS";
            motivo = "Se registraron " + rafaga.size() + " tareas de este objetivo en menos de "
                    + SEGUNDOS_RAFAGA + " segundos.";
            evidencia = "Tareas marcadas: " + rafaga.stream().map(valor -> valor.getTitulo())
                    .distinct().limit(5).reduce((a, b) -> a + ", " + b).orElse("");
        }

        // Regla 2: tarea de largo plazo cerrada el mismo dia en que se creo el objetivo.
        if (regla == null && tarea.getPeriodicidad() != Enums.Periodicidad.DIARIA) {
            LocalDate creacion = objetivo.getFechaCreacion()
                    .atZone(ZoneId.systemDefault()).toLocalDate();
            if (creacion.equals(LocalDate.now())) {
                regla = "CIERRE_INMEDIATO";
                motivo = "Se cerro una tarea " + tarea.getPeriodicidad().name().toLowerCase()
                        + " el mismo dia en que se creo el objetivo.";
                evidencia = "Objetivo creado el " + creacion + " y tarea '" + tarea.getTitulo()
                        + "' marcada como cumplida hoy.";
            }
        }

        // Regla 3: cumplimiento masivo retroactivo en el mismo objetivo.
        if (regla == null) {
            long cumplidasHoy = tareas.findByObjetivoIdAndFechaCumplimientoAfter(
                            objetivo.getId(),
                            LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant())
                    .size();
            long total = tareas.countByObjetivoId(objetivo.getId());
            if (total >= 5 && cumplidasHoy >= Math.max(5, total * 0.6)) {
                regla = "CUMPLIMIENTO_MASIVO";
                motivo = "Se marcaron " + cumplidasHoy + " de " + total
                        + " tareas del objetivo en un solo dia.";
                evidencia = "Registros del dia: " + cumplidasHoy + " sobre un plan de "
                        + total + " tareas.";
            }
        }

        if (regla == null) {
            return Optional.empty();
        }

        Sospecha sospecha = new Sospecha(usuario.getId(), tarea.getId(), objetivo.getId(),
                regla, motivo, evidencia,
                Instant.now().plus(HORAS_PLAZO_REVISION, ChronoUnit.HOURS));
        sospecha.pasarARevision();
        sospechas.save(sospecha);

        // HE-10-HU04: se notifica el motivo concreto y se abre la revision.
        notificaciones.crear(usuario, Enums.TipoNotificacion.SOSPECHA,
                "Revisa tu ultimo registro", motivo + " Confirma o corrige tu registro antes "
                        + "de que venza el plazo.", "!");
        return Optional.of(sospecha);
    }

    // ------------------------------------------------------------------
    // HE-10-HU04: revision por parte del usuario
    // ------------------------------------------------------------------

    public List<Sospecha> listar(Long usuarioId) {
        return sospechas.findByUsuarioIdOrderByFechaDeteccionDesc(usuarioId);
    }

    public List<Sospecha> pendientes(Long usuarioId) {
        return sospechas.findByUsuarioIdAndEstadoIn(usuarioId,
                List.of(Enums.EstadoSospecha.REGISTRADA, Enums.EstadoSospecha.EN_REVISION));
    }

    /**
     * El usuario responde a una sospecha.
     *
     * @param reconoce {@code true} si acepta que el registro no era real, lo que
     *                 dispara el evento del dios de las mentiras; {@code false}
     *                 si confirma que su registro era legitimo.
     */
    @Transactional
    public Map<String, Object> responder(Long usuarioId, Long sospechaId, boolean reconoce,
                                         String comentario) {
        Sospecha sospecha = sospechas.findByIdAndUsuarioId(sospechaId, usuarioId)
                .orElseThrow(() -> ApiException.noEncontrado("La sospecha"));
        if (sospecha.getEstado() == Enums.EstadoSospecha.CONFIRMADA
                || sospecha.getEstado() == Enums.EstadoSospecha.DESCARTADA) {
            throw ApiException.conflicto("Esta revision ya fue resuelta", "estado");
        }

        if (!reconoce) {
            sospecha.descartar(comentario);
            sospechas.save(sospecha);
            Map<String, Object> salida = new LinkedHashMap<>();
            salida.put("resultado", "DESCARTADA");
            salida.put("mensaje", "Gracias por confirmar. No se aplico ninguna consecuencia "
                    + "y tu registro se mantiene tal como lo dejaste.");
            return salida;
        }
        return aplicarCastigo(sospecha, comentario, "Reconociste que el registro no era real.");
    }

    // ------------------------------------------------------------------
    // HE-10-HU05: evento del dios de las mentiras
    // ------------------------------------------------------------------

    /**
     * Revierte exactamente la experiencia y los items obtenidos por el registro
     * falso y aplica un estado temporal de penalizacion, recuperable cumpliendo
     * honestamente las siguientes tareas.
     */
    @Transactional
    public Map<String, Object> aplicarCastigo(Sospecha sospecha, String comentario,
                                              String causa) {
        Usuario usuario = usuarios.findById(Objects.requireNonNull(sospecha.getUsuarioId()))
                .orElseThrow(() -> ApiException.noEncontrado("El usuario"));

        int revertida = 0;
        Optional<Tarea> tarea = tareas.findById(Objects.requireNonNull(sospecha.getTareaId()));
        if (tarea.isPresent()) {
            revertida = recompensas.retirarExperiencia(usuario.getId(),
                    tarea.get().getExperienciaBase());
            tarea.get().revertirCumplimiento();
            tareas.save(Objects.requireNonNull(tarea.get()));

            // El nivel de preparacion del objetivo tambien pierde lo que gano de mas.
            objetivos.findById(Objects.requireNonNull(sospecha.getObjetivoId())).ifPresent(objetivo -> {
                long total = Math.max(1, tareas.countByObjetivoId(objetivo.getId()));
                objetivo.ajustarPreparacion(-(100.0 / total));
                objetivos.save(objetivo);
            });
        }

        usuario.penalizar(TAREAS_REDENCION);
        usuarios.save(usuario);

        sospecha.confirmar(revertida, comentario);
        sospechas.save(sospecha);

        notificaciones.crear(usuario, Enums.TipoNotificacion.SOSPECHA,
                "El dios de las mentiras bajo de la cumbre",
                "Se revirtieron " + revertida + " puntos de experiencia obtenidos de mas. "
                        + "Cumple " + TAREAS_REDENCION + " tareas honestamente para levantar "
                        + "la penalizacion.", "X");

        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("resultado", "CONFIRMADA");
        salida.put("causa", causa);
        salida.put("experienciaRevertida", revertida);
        salida.put("tareasParaRedencion", TAREAS_REDENCION);
        salida.put("escena", "El Que Cuenta los Dias levanta la vista de su libro y, por "
                + "primera vez, encuentra un numero que no cuadra. No grita. Solo tacha "
                + "la linea de mas y sigue contando. Sobre la ladera queda una marca "
                + "tibia que se borrara sola cuando vuelvas a cumplir de verdad.");
        salida.put("mensaje", "El castigo es proporcional y recuperable: lo que cumpliste "
                + "de verdad no se borro.");
        return salida;
    }

    /**
     * Cierra las revisiones cuyo plazo vencio sin respuesta del usuario.
     * La penalizacion solo se ejecuta en ese caso o cuando el usuario reconoce
     * el incumplimiento.
     */
    @Transactional
    public int procesarRevisionesVencidas() {
        List<Sospecha> vencidas = sospechas.findByEstadoInAndFechaLimiteRespuestaLessThan(
                List.of(Enums.EstadoSospecha.REGISTRADA, Enums.EstadoSospecha.EN_REVISION),
                Instant.now());
        for (Sospecha sospecha : vencidas) {
            aplicarCastigo(sospecha, null, "Vencio el plazo de revision sin respuesta.");
        }
        return vencidas.size();
    }

    /** Registra una tarea cumplida honestamente para avanzar en la redencion. */
    @Transactional
    public boolean avanzarRedencion(Usuario usuario) {
        if (!usuario.isPenalizado()) {
            return false;
        }
        boolean levantada = usuario.avanzarRedencion();
        usuarios.save(usuario);
        if (levantada) {
            notificaciones.crear(usuario, Enums.TipoNotificacion.SOSPECHA,
                    "La marca se borro",
                    "Cumpliste lo que prometiste. La penalizacion quedo levantada y tu "
                            + "experiencia vuelve a contar completa.", "+");
        }
        return levantada;
    }

    /** Tiempo restante para responder una sospecha, en horas. */
    public long horasParaResponder(Sospecha sospecha) {
        return Math.max(0, Duration.between(Instant.now(),
                sospecha.getFechaLimiteRespuesta()).toHours());
    }
}
