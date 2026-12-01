package com.roommind.config;

import java.util.Objects;

import com.roommind.honestidad.HonestidadServicio;
import com.roommind.objetivo.MazmorraServicio;
import com.roommind.objetivo.Objetivo;
import com.roommind.objetivo.ObjetivoRepositorio;
import com.roommind.objetivo.TareaServicio;
import com.roommind.progreso.NotificacionServicio;
import com.roommind.shared.Enums;
import com.roommind.usuario.UsuarioRepositorio;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Procesos programados que mantienen vivo el ciclo del juego.
 *
 * <p>Son los "jobs programados" que piden las especificaciones tecnicas de
 * HE-03-HU08, HE-06-HU05, HE-08-HU02 CA-02, HE-08-HU04 y HE-10-HU04.</p>
 */
@Component
public class TareasProgramadas {

    private static final Logger LOG = LoggerFactory.getLogger(TareasProgramadas.class);

    private final TareaServicio tareas;
    private final MazmorraServicio mazmorras;
    private final HonestidadServicio honestidad;
    private final ObjetivoRepositorio objetivos;
    private final UsuarioRepositorio usuarios;
    private final NotificacionServicio notificaciones;

    public TareasProgramadas(TareaServicio tareas, MazmorraServicio mazmorras,
                             HonestidadServicio honestidad, ObjetivoRepositorio objetivos,
                             UsuarioRepositorio usuarios,
                             NotificacionServicio notificaciones) {
        this.tareas = tareas;
        this.mazmorras = mazmorras;
        this.honestidad = honestidad;
        this.objetivos = objetivos;
        this.usuarios = usuarios;
        this.notificaciones = notificaciones;
    }

    /**
     * Cierre diario: marca incumplidas las tareas vencidas, abre las mazmorras
     * cuyo plazo llego y resuelve las revisiones sin respuesta.
     * Se ejecuta cada hora para que el prototipo reaccione rapido.
     */
    @Scheduled(cron = "0 5 * * * *")
    public void cicloHorario() {
        int cerradas = tareas.cerrarPeriodosVencidos();
        int abiertas = mazmorras.abrirMazmorrasVencidas();
        int castigos = honestidad.procesarRevisionesVencidas();
        if (cerradas + abiertas + castigos > 0) {
            LOG.info("Ciclo Room Mind: {} tareas vencidas, {} mazmorras abiertas, "
                    + "{} revisiones resueltas", cerradas, abiertas, castigos);
        }
    }

    /**
     * Recordatorios de fechas limite proximas, respetando la antelacion que
     * cada usuario configuro (HE-06-HU05).
     */
    @Scheduled(cron = "0 0 9 * * *")
    public void recordatorios() {
        LocalDate hoy = LocalDate.now();
        for (Objetivo objetivo : objetivos.findByEstadoAndEliminadoFalse(
                Enums.EstadoObjetivo.PREPARACION)) {
            usuarios.findById(Objects.requireNonNull(objetivo.getUsuarioId())).ifPresent(usuario -> {
                long horas = ChronoUnit.HOURS.between(hoy.atStartOfDay(),
                        objetivo.getFechaLimite().atStartOfDay());
                if (horas > 0 && horas <= usuario.getAntelacionRecordatorioHoras()) {
                    notificaciones.crear(usuario, Enums.TipoNotificacion.RECORDATORIO,
                            objetivo.getTitulo() + " vence pronto",
                            "Quedan " + objetivo.diasRestantes(hoy) + " dia(s) y tu "
                                    + "preparacion va en "
                                    + (int) Math.round(objetivo.getNivelPreparacion())
                                    + "/100.", "!");
                }
            });
        }
    }
}
