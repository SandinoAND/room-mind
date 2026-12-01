package com.roommind.progreso;

import java.util.Objects;

import com.roommind.avatar.AvatarServicio;
import com.roommind.catalogo.ItemCatalogo;
import com.roommind.catalogo.ItemCatalogoRepositorio;
import com.roommind.catalogo.LogroCatalogo;
import com.roommind.catalogo.LogroCatalogoRepositorio;
import com.roommind.objetivo.IntentoMazmorra;
import com.roommind.objetivo.IntentoMazmorraRepositorio;
import com.roommind.objetivo.Objetivo;
import com.roommind.objetivo.ObjetivoRepositorio;
import com.roommind.objetivo.ObjetivoServicio;
import com.roommind.objetivo.TareaServicio;
import com.roommind.recompensa.ItemInventario;
import com.roommind.recompensa.ItemInventarioRepositorio;
import com.roommind.recompensa.LogroUsuario;
import com.roommind.recompensa.LogroUsuarioRepositorio;
import com.roommind.shared.Enums;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Seguimiento y visualizacion del progreso (epica HE-06): panel principal,
 * estadisticas de cumplimiento, linea de tiempo de logros e inventario.
 */
@Service
public class ProgresoServicio {

    private final ObjetivoRepositorio objetivos;
    private final IntentoMazmorraRepositorio intentos;
    private final ItemInventarioRepositorio inventario;
    private final ItemCatalogoRepositorio itemsCatalogo;
    private final LogroUsuarioRepositorio logrosUsuario;
    private final LogroCatalogoRepositorio logrosCatalogo;
    private final AvatarServicio avatarServicio;
    private final ObjetivoServicio objetivoServicio;
    private final TareaServicio tareaServicio;
    private final NotificacionServicio notificaciones;

    public ProgresoServicio(ObjetivoRepositorio objetivos, IntentoMazmorraRepositorio intentos,
                            ItemInventarioRepositorio inventario,
                            ItemCatalogoRepositorio itemsCatalogo,
                            LogroUsuarioRepositorio logrosUsuario,
                            LogroCatalogoRepositorio logrosCatalogo,
                            AvatarServicio avatarServicio, ObjetivoServicio objetivoServicio,
                            TareaServicio tareaServicio, NotificacionServicio notificaciones) {
        this.objetivos = objetivos;
        this.intentos = intentos;
        this.inventario = inventario;
        this.itemsCatalogo = itemsCatalogo;
        this.logrosUsuario = logrosUsuario;
        this.logrosCatalogo = logrosCatalogo;
        this.avatarServicio = avatarServicio;
        this.objetivoServicio = objetivoServicio;
        this.tareaServicio = tareaServicio;
        this.notificaciones = notificaciones;
    }

    /**
     * Panel principal (HE-06-HU01): nivel, experiencia, misiones activas y
     * ultimos logros en una sola respuesta.
     */
    public Map<String, Object> dashboard(Long usuarioId) {
        List<Objetivo> todos = objetivos
                .findByUsuarioIdAndEliminadoFalseOrderByFechaLimiteAsc(usuarioId);
        LocalDate hoy = LocalDate.now();

        List<Map<String, Object>> activos = todos.stream()
                .filter(o -> o.getEstado() == Enums.EstadoObjetivo.PREPARACION
                        || o.getEstado() == Enums.EstadoObjetivo.MAZMORRA_DISPONIBLE)
                .map(objetivoServicio::resumen)
                .toList();

        // Tareas de hoy, para que el panel diga que hacer ahora mismo.
        List<Map<String, Object>> tareasHoy = new ArrayList<>();
        for (Objetivo objetivo : todos) {
            if (objetivo.getEstado() != Enums.EstadoObjetivo.PREPARACION) {
                continue;
            }
            Map<String, Object> detalle = objetivoServicio.detalle(usuarioId, objetivo.getId());
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> tareas =
                    (List<Map<String, Object>>) detalle.get("tareas");
            for (Map<String, Object> tarea : tareas) {
                if (Boolean.TRUE.equals(tarea.get("esDeHoy"))) {
                    Map<String, Object> item = new LinkedHashMap<>(tarea);
                    item.put("objetivoId", objetivo.getId());
                    item.put("objetivoTitulo", objetivo.getTitulo());
                    tareasHoy.add(item);
                }
            }
        }

        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("avatar", avatarServicio.vista(usuarioId));
        salida.put("objetivosActivos", activos);
        salida.put("tareasDeHoy", tareasHoy);
        salida.put("mazmorrasDisponibles", todos.stream()
                .filter(o -> o.getEstado() == Enums.EstadoObjetivo.MAZMORRA_DISPONIBLE)
                .map(objetivoServicio::resumen).toList());
        salida.put("proximosAVencer", todos.stream()
                .filter(o -> o.getEstado() == Enums.EstadoObjetivo.PREPARACION)
                .filter(o -> o.diasRestantes(hoy) >= 0 && o.diasRestantes(hoy) <= 3)
                .map(objetivoServicio::resumen).toList());
        salida.put("ultimosLogros", logros(usuarioId).stream().limit(4).toList());
        salida.put("racha", tareaServicio.calcularRacha(usuarioId));
        salida.put("tareasCumplidasTotales", tareaServicio.contarTareasCumplidas(usuarioId));
        salida.put("notificacionesSinLeer", notificaciones.sinLeer(usuarioId));
        salida.put("estadisticas", estadisticas(usuarioId, null, null));
        return salida;
    }

    /**
     * Estadisticas de objetivos completados frente a los propuestos
     * (HE-06-HU03), con filtro opcional por rango de fechas.
     */
    public Map<String, Object> estadisticas(Long usuarioId, LocalDate desde, LocalDate hasta) {
        List<Objetivo> todos = objetivos
                .findByUsuarioIdAndEliminadoFalseOrderByFechaLimiteAsc(usuarioId).stream()
                .filter(o -> dentroDelRango(o.getFechaCreacion(), desde, hasta))
                .toList();

        long total = todos.size();
        long superados = todos.stream()
                .filter(o -> o.getEstado() == Enums.EstadoObjetivo.SUPERADO).count();
        long fallidos = todos.stream()
                .filter(o -> o.getEstado() == Enums.EstadoObjetivo.FALLIDO).count();
        long enCurso = total - superados - fallidos;

        // Desglose por categoria, util para el filtro de HE-11-HU04.
        Map<String, Integer> porCategoria = new LinkedHashMap<>();
        for (Objetivo objetivo : todos) {
            porCategoria.merge(objetivo.getCategoriaCodigo(), 1, (actual, incremento) -> Objects.requireNonNull(actual) + Objects.requireNonNull(incremento));
        }

        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("objetivosPropuestos", total);
        salida.put("objetivosSuperados", superados);
        salida.put("objetivosFallidos", fallidos);
        salida.put("objetivosEnCurso", enCurso);
        salida.put("porcentajeCumplimiento",
                total == 0 ? 0 : (int) Math.round(superados * 100.0 / total));
        salida.put("tareasCumplidas", tareaServicio.contarTareasCumplidas(usuarioId));
        salida.put("porCategoria", porCategoria);
        salida.put("desde", desde);
        salida.put("hasta", hasta);
        return salida;
    }

    /**
     * Linea de tiempo cronologica de misiones completadas y logros obtenidos
     * (HE-06-HU04).
     */
    public List<Map<String, Object>> lineaTiempo(Long usuarioId) {
        List<Map<String, Object>> eventos = new ArrayList<>();

        for (Objetivo objetivo : objetivos
                .findByUsuarioIdAndEliminadoFalseOrderByFechaLimiteAsc(usuarioId)) {
            for (IntentoMazmorra intento : intentos
                    .findByObjetivoIdOrderByNumeroAsc(objetivo.getId())) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("tipo", intento.getResultado() == Enums.ResultadoIntento.VICTORIA
                        ? "VICTORIA" : "DERROTA");
                item.put("fecha", intento.getFechaResolucion());
                item.put("titulo", intento.getResultado() == Enums.ResultadoIntento.VICTORIA
                        ? "Venciste a " + objetivo.getEnemigoNombre()
                        : "Caiste ante " + objetivo.getEnemigoNombre());
                item.put("detalle", objetivo.getTitulo() + " - intento "
                        + intento.getNumero() + ", " + intento.getEtapasSuperadas() + "/"
                        + intento.getEtapasTotales() + " etapas superadas.");
                item.put("icono", intento.getResultado() == Enums.ResultadoIntento.VICTORIA
                        ? "V" : "x");
                eventos.add(item);
            }
            Map<String, Object> creacion = new LinkedHashMap<>();
            creacion.put("tipo", "OBJETIVO_CREADO");
            creacion.put("fecha", objetivo.getFechaCreacion());
            creacion.put("titulo", "Registraste " + objetivo.getTitulo());
            creacion.put("detalle", "Nacio " + objetivo.getEnemigoNombre() + " en "
                    + objetivo.getAmbienteMazmorra() + ".");
            creacion.put("icono", "+");
            eventos.add(creacion);
        }

        for (Map<String, Object> logro : logros(usuarioId)) {
            if (!Boolean.TRUE.equals(logro.get("desbloqueado"))) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("tipo", "LOGRO");
            item.put("fecha", logro.get("fechaDesbloqueo"));
            item.put("titulo", "Logro: " + logro.get("nombre"));
            item.put("detalle", logro.get("descripcion"));
            item.put("icono", logro.get("icono"));
            eventos.add(item);
        }

        // Mas recientes primero; los registros sin fecha quedan al final.
        Comparator<Map<String, Object>> porFechaDescendente = Comparator.comparing(
                (Map<String, Object> evento) -> {
                    Object fecha = evento.get("fecha");
                    return fecha instanceof Instant instante ? instante : Instant.EPOCH;
                }).reversed();
        eventos.sort(porFechaDescendente);
        return eventos;
    }

    /** Inventario con los datos del catalogo resueltos (HE-05-HU04). */
    public List<Map<String, Object>> inventario(Long usuarioId) {
        List<Map<String, Object>> salida = new ArrayList<>();
        for (ItemInventario item : inventario
                .findByUsuarioIdOrderByFechaObtencionDesc(usuarioId)) {
            Optional<ItemCatalogo> definicion = itemsCatalogo.findById(Objects.requireNonNull(item.getItemCodigo()));
            Map<String, Object> vista = new LinkedHashMap<>();
            vista.put("id", item.getId());
            vista.put("codigo", item.getItemCodigo());
            vista.put("nombre", definicion.map(valor -> valor.getNombre())
                    .orElse(item.getItemCodigo()));
            vista.put("descripcion", definicion.map(valor -> valor.getDescripcion()).orElse(""));
            vista.put("tipo", definicion.map(valor -> valor.getTipo()).orElse(null));
            vista.put("rareza", definicion.map(valor -> valor.getRareza()).orElse(null));
            vista.put("icono", definicion.map(valor -> valor.getIcono()).orElse("?"));
            vista.put("bonoMazmorra", definicion.map(valor -> valor.getBonoMazmorra()).orElse(0));
            vista.put("cantidad", item.getCantidad());
            vista.put("equipado", item.isEquipado());
            vista.put("origen", item.getOrigen());
            vista.put("detalleOrigen", item.getDetalleOrigen());
            vista.put("fechaObtencion", item.getFechaObtencion());
            salida.add(vista);
        }
        return salida;
    }

    /** Logros con su estado: los no obtenidos se muestran como pendientes. */
    public List<Map<String, Object>> logros(Long usuarioId) {
        List<LogroUsuario> obtenidos = logrosUsuario
                .findByUsuarioIdOrderByFechaDesbloqueoDesc(usuarioId);
        Map<String, Instant> fechas = new LinkedHashMap<>();
        obtenidos.forEach(l -> fechas.put(l.getLogroCodigo(), l.getFechaDesbloqueo()));

        List<Map<String, Object>> salida = new ArrayList<>();
        for (LogroCatalogo logro : logrosCatalogo.findAll()) {
            boolean desbloqueado = fechas.containsKey(logro.getCodigo());
            Map<String, Object> vista = new LinkedHashMap<>();
            vista.put("codigo", logro.getCodigo());
            vista.put("nombre", logro.getNombre());
            vista.put("descripcion", logro.getDescripcion());
            vista.put("icono", logro.getIcono());
            vista.put("condicion", logro.getCondicion());
            vista.put("valorRequerido", logro.getValorRequerido());
            vista.put("desbloqueado", desbloqueado);
            vista.put("fechaDesbloqueo", fechas.get(logro.getCodigo()));
            salida.add(vista);
        }
        salida.sort(Comparator.comparing(
                v -> Boolean.TRUE.equals(v.get("desbloqueado")) ? 0 : 1));
        return salida;
    }

    private static boolean dentroDelRango(Instant fecha, LocalDate desde, LocalDate hasta) {
        if (fecha == null) {
            return true;
        }
        LocalDate dia = fecha.atZone(ZoneId.systemDefault()).toLocalDate();
        if (desde != null && dia.isBefore(desde)) {
            return false;
        }
        return hasta == null || !dia.isAfter(hasta);
    }
}
