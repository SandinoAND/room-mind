package com.roommind.progreso;

import com.roommind.config.FiltroAutenticacion;
import com.roommind.recompensa.RecompensaServicio;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de progreso, inventario, logros y notificaciones
 * (epicas HE-05-HU04, HE-05-HU06 y HE-06).
 */
@RestController
@RequestMapping("/api")
public class ProgresoControlador {

    private final ProgresoServicio progreso;
    private final NotificacionServicio notificaciones;
    private final RecompensaServicio recompensas;

    public ProgresoControlador(ProgresoServicio progreso, NotificacionServicio notificaciones,
                               RecompensaServicio recompensas) {
        this.progreso = progreso;
        this.notificaciones = notificaciones;
        this.recompensas = recompensas;
    }

    /** HE-06-HU01: panel principal con todo el resumen. */
    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return progreso.dashboard(usuarioId);
    }

    /** HE-06-HU03: estadisticas con filtro por rango de fechas. */
    @GetMapping("/estadisticas")
    public Map<String, Object> estadisticas(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return progreso.estadisticas(usuarioId, desde, hasta);
    }

    /** HE-06-HU04: linea de tiempo de logros y enfrentamientos. */
    @GetMapping("/linea-tiempo")
    public List<Map<String, Object>> lineaTiempo(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return progreso.lineaTiempo(usuarioId);
    }

    /** HE-05-HU04: inventario de recompensas. */
    @GetMapping("/inventario")
    public List<Map<String, Object>> inventario(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return progreso.inventario(usuarioId);
    }

    /** Equipa o desequipa un item para que su bono cuente en la mazmorra. */
    @PatchMapping("/inventario/{id}/equipar")
    public Map<String, Object> equipar(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long id) {
        var item = recompensas.alternarEquipado(usuarioId, id);
        return Map.of("id", item.getId(), "equipado", item.isEquipado(),
                "bonoEquipoTotal", recompensas.bonoDeEquipo(usuarioId).bono());
    }

    /** HE-05-HU06: logros desbloqueados y pendientes. */
    @GetMapping("/logros")
    public List<Map<String, Object>> logros(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return progreso.logros(usuarioId);
    }

    // --- Notificaciones (HE-06-HU05) ---

    @GetMapping("/notificaciones")
    public List<Notificacion> listarNotificaciones(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return notificaciones.listar(usuarioId);
    }

    @PatchMapping("/notificaciones/{id}/leida")
    public Map<String, Object> marcarLeida(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long id) {
        notificaciones.marcarLeida(usuarioId, id);
        return Map.of("sinLeer", notificaciones.sinLeer(usuarioId));
    }

    @PatchMapping("/notificaciones/leidas")
    public Map<String, Object> marcarTodas(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return Map.of("marcadas", notificaciones.marcarTodasLeidas(usuarioId));
    }
}
