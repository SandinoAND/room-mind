package com.roommind.objetivo;

import java.util.Objects;

import com.roommind.catalogo.NivelDificultad;
import com.roommind.catalogo.NivelDificultadRepositorio;
import com.roommind.honestidad.HonestidadServicio;
import com.roommind.honestidad.Sospecha;
import com.roommind.recompensa.RecompensaServicio;
import com.roommind.shared.ApiException;
import com.roommind.shared.Enums;
import com.roommind.usuario.Usuario;
import com.roommind.usuario.UsuarioRepositorio;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cumplimiento de tareas durante la fase de preparacion (HE-08-HU02 y HU03).
 *
 * <p>Registrar una tarea es una operacion atomica: valida las reglas de
 * honestidad, actualiza la tarea, otorga experiencia e items, recalcula el
 * nivel de preparacion del objetivo y evalua los patrones sospechosos.</p>
 */
@Service
public class TareaServicio {

    private final TareaRepositorio tareas;
    private final ObjetivoRepositorio objetivos;
    private final UsuarioRepositorio usuarios;
    private final NivelDificultadRepositorio dificultades;
    private final RecompensaServicio recompensas;
    private final HonestidadServicio honestidad;
    private final ObjetivoServicio objetivoServicio;

    public TareaServicio(TareaRepositorio tareas, ObjetivoRepositorio objetivos,
                         UsuarioRepositorio usuarios, NivelDificultadRepositorio dificultades,
                         RecompensaServicio recompensas, HonestidadServicio honestidad,
                         ObjetivoServicio objetivoServicio) {
        this.tareas = tareas;
        this.objetivos = objetivos;
        this.usuarios = usuarios;
        this.dificultades = dificultades;
        this.recompensas = recompensas;
        this.honestidad = honestidad;
        this.objetivoServicio = objetivoServicio;
    }

    /** Resultado de registrar el cumplimiento de una tarea. */
    public record ResultadoCumplimiento(RecompensaServicio.Entrega entrega,
                                        int nivelPreparacion, int progreso,
                                        Long sospechaId, String avisoSospecha,
                                        boolean penalizacionLevantada, String mensaje) {
    }

    // ------------------------------------------------------------------
    // HE-10-HU01: requisitos antes de completar
    // ------------------------------------------------------------------

    public Map<String, Object> requisitos(Long usuarioId, Long tareaId) {
        Tarea tarea = tareas.findById(Objects.requireNonNull(tareaId))
                .orElseThrow(() -> ApiException.noEncontrado("La tarea"));
        Objetivo objetivo = objetivoServicio.obtener(usuarioId, tarea.getObjetivoId());
        return honestidad.requisitos(tarea, objetivo);
    }

    // ------------------------------------------------------------------
    // HE-08-HU02: registro de cumplimiento
    // ------------------------------------------------------------------

    @Transactional
    public ResultadoCumplimiento completar(Long usuarioId, Long tareaId, String evidencia,
                                              String imagenEvidencia) {
        Tarea tarea = tareas.findById(Objects.requireNonNull(tareaId))
                .orElseThrow(() -> ApiException.noEncontrado("La tarea"));
        Objetivo objetivo = objetivoServicio.obtener(usuarioId, tarea.getObjetivoId());

        if (objetivo.getEstado() != Enums.EstadoObjetivo.PREPARACION) {
            throw ApiException.conflicto(
                    "Este objetivo ya no esta en fase de preparacion", "estado");
        }

        // Reglas de honestidad: ventana valida, evidencia y frecuencia (HE-10-HU02).
        honestidad.validarCumplimiento(tarea, objetivo, evidencia);

        Usuario usuario = usuarios.findById(Objects.requireNonNull(usuarioId))
                .orElseThrow(() -> ApiException.noEncontrado("El usuario"));

        validarImagen(imagenEvidencia);
        tarea.marcarCumplida(evidencia);
        tarea.adjuntarImagenEvidencia(imagenEvidencia);
        tareas.save(tarea);

        // El nivel de preparacion sube de forma proporcional al tamano del plan.
        long total = Math.max(1, tareas.countByObjetivoId(objetivo.getId()));
        objetivo.ajustarPreparacion(100.0 / total);
        objetivos.save(objetivo);

        // Experiencia ajustada por la dificultad del objetivo (HE-05-HU01).
        double multiplicador = dificultades.findById(Objects.requireNonNull(objetivo.getDificultadCodigo()))
                .map(valor -> valor.getMultiplicadorExperiencia()).orElse(1.0);
        int experiencia = (int) Math.round(tarea.getExperienciaBase() * multiplicador);

        // Items: solo en hitos, para que conserven su valor.
        List<String> items = new ArrayList<>();
        long cumplidasObjetivo = tareas.countByObjetivoIdAndEstado(objetivo.getId(),
                Enums.EstadoTarea.CUMPLIDA);
        if (cumplidasObjetivo % 5 == 0) {
            int orden = dificultades.findById(Objects.requireNonNull(objetivo.getDificultadCodigo()))
                    .map(valor -> valor.getOrden()).orElse(3);
            String item = recompensas.itemParaDificultad(orden);
            if (item != null) {
                items.add(item);
            }
        }

        RecompensaServicio.Entrega entrega = recompensas.otorgar(usuarioId, experiencia, items,
                Enums.OrigenItem.MISION, "Tarea cumplida: " + tarea.getTitulo());

        // Logros que dependen de contadores de tareas (HE-05-HU06).
        long tareasCumplidasTotales = contarTareasCumplidas(usuarioId);
        recompensas.revisarLogrosDeTareas(usuarioId, tareasCumplidasTotales,
                calcularRacha(usuarioId));

        // Avance en la redencion si el usuario estaba penalizado (HE-10-HU05 CA-02).
        boolean levantada = honestidad.avanzarRedencion(usuario);

        // Deteccion de patrones sospechosos: registra, no castiga (HE-10-HU03).
        Optional<Sospecha> sospecha = honestidad.detectar(usuario, tarea, objetivo);

        int progreso = (int) Math.round(cumplidasObjetivo * 100.0 / total);
        return new ResultadoCumplimiento(entrega,
                (int) Math.round(objetivo.getNivelPreparacion()), progreso,
                sospecha.map(valor -> valor.getId()).orElse(null),
                sospecha.map(valor -> valor.getMotivo()).orElse(null),
                levantada, entrega.mensaje());
    }

    // ------------------------------------------------------------------
    // HE-03-HU05: sub-misiones agregadas despues de crear el objetivo
    // ------------------------------------------------------------------

    @Transactional
    public List<Map<String, Object>> agregarTarea(Long usuarioId, Long objetivoId, String titulo,
                                                  Enums.Periodicidad periodicidad,
                                                  Integer experienciaBase) {
        Objetivo objetivo = objetivoServicio.obtener(usuarioId, objetivoId);
        if (!objetivo.admiteEdicion()) {
            throw ApiException.conflicto(
                    "No se pueden agregar tareas a un objetivo ya resuelto", "estado");
        }
        if (titulo == null || titulo.isBlank()) {
            throw ApiException.invalido("La tarea necesita un titulo", "titulo");
        }
        Enums.Periodicidad usada = periodicidad == null ? Enums.Periodicidad.SEMANAL : periodicidad;
        int experiencia = experienciaBase == null ? 20 : experienciaBase;

        LocalDate inicio = LocalDate.now();
        int secuencia = (int) tareas.countByObjetivoId(objetivoId) + 1;
        List<Tarea> nuevas = new ArrayList<>();
        int repeticiones = 0;
        while (!inicio.isAfter(objetivo.getFechaLimite()) && repeticiones < 60) {
            LocalDate fin = inicio.plusDays(usada.getDias() - 1L);
            if (fin.isAfter(objetivo.getFechaLimite())) {
                fin = objetivo.getFechaLimite();
            }
            nuevas.add(new Tarea(objetivoId, titulo.trim(), usada, inicio, fin, experiencia,
                    false, secuencia++));
            inicio = fin.plusDays(1);
            repeticiones++;
        }
        tareas.saveAll(nuevas);

        // Al cambiar el tamano del plan se recalcula la preparacion acumulada.
        recalcularPreparacion(objetivo);
        return nuevas.stream().map(objetivoServicio::vistaTarea).toList();
    }

    @Transactional
    public void eliminarTarea(Long usuarioId, Long objetivoId, Long tareaId) {
        Objetivo objetivo = objetivoServicio.obtener(usuarioId, objetivoId);
        Tarea tarea = tareas.findByIdAndObjetivoId(tareaId, objetivoId)
                .orElseThrow(() -> ApiException.noEncontrado("La tarea"));
        if (tarea.getEstado() == Enums.EstadoTarea.CUMPLIDA) {
            throw ApiException.conflicto(
                    "No se puede eliminar una tarea ya cumplida: su registro es parte de "
                            + "tu progreso", "estado");
        }
        tareas.delete(tarea);
        recalcularPreparacion(objetivo);
    }

    // ------------------------------------------------------------------
    // HE-08-HU03: consulta del nivel de preparacion
    // ------------------------------------------------------------------

    /**
     * Estado de preparacion con la dificultad estimada de la mazmorra y la
     * explicacion de de que depende.
     */
    public Map<String, Object> preparacion(Long usuarioId, Long objetivoId) {
        Objetivo objetivo = objetivoServicio.obtener(usuarioId, objetivoId);
        long total = Math.max(1, tareas.countByObjetivoId(objetivoId));
        long cumplidas = tareas.countByObjetivoIdAndEstado(objetivoId,
                Enums.EstadoTarea.CUMPLIDA);
        long incumplidas = tareas.countByObjetivoIdAndEstado(objetivoId,
                Enums.EstadoTarea.INCUMPLIDA);

        NivelDificultad base = dificultades.findById(Objects.requireNonNull(objetivo.getDificultadCodigo())).orElse(null);
        int dificultadBase = base == null ? 60 : (int) (base.getOrden() * 20);
        int porcentajeCumplido = (int) Math.round(cumplidas * 100.0 / total);

        // Dificultad estimada = dificultad base de la categoria menos el
        // porcentaje de tareas cumplidas (HE-08-HU03).
        int dificultadEstimada = Math.max(5, dificultadBase - porcentajeCumplido / 2);

        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("objetivoId", objetivoId);
        salida.put("estado", objetivo.getEstado());
        salida.put("tareasTotales", total);
        salida.put("tareasCumplidas", cumplidas);
        salida.put("tareasIncumplidas", incumplidas);
        salida.put("porcentajeCumplido", porcentajeCumplido);
        salida.put("nivelPreparacion", (int) Math.round(objetivo.getNivelPreparacion()));
        salida.put("dificultadBase", dificultadBase);
        salida.put("dificultadEstimada", dificultadEstimada);
        salida.put("dificultadNombre", base == null ? "Normal" : base.getNombre());
        salida.put("diasRestantes", objetivo.diasRestantes(LocalDate.now()));
        salida.put("pronostico", pronostico(objetivo.getNivelPreparacion()));
        salida.put("explicacion", "La dificultad de la mazmorra depende de la dificultad base "
                + "de la categoria, del porcentaje de tareas que cumplas antes de la fecha "
                + "limite, del nivel de tu avatar y de los items que lleves equipados.");
        return salida;
    }

    private static String pronostico(double nivelPreparacion) {
        if (nivelPreparacion >= 75) {
            return "Vas bien encaminado. Con este nivel de preparacion la mazmorra deberia "
                    + "caer sin sobresaltos.";
        }
        if (nivelPreparacion >= 45) {
            return "Vas a medio camino. Si mantienes el ritmo llegaras con margen.";
        }
        if (nivelPreparacion >= 20) {
            return "La preparacion va corta. Necesitas apretar antes de la fecha limite.";
        }
        return "Con esta preparacion la mazmorra te va a pasar por encima. Todavia hay tiempo.";
    }

    // ------------------------------------------------------------------
    // Cierre de periodos vencidos (job diario)
    // ------------------------------------------------------------------

    /**
     * Marca como incumplidas las tareas cuyo periodo vencio y reduce el nivel de
     * preparacion acumulado (HE-08-HU02 CA-02).
     */
    @Transactional
    public int cerrarPeriodosVencidos() {
        List<Tarea> vencidas = tareas.findByEstadoAndPeriodoFinLessThan(
                Enums.EstadoTarea.PENDIENTE, LocalDate.now());
        for (Tarea tarea : vencidas) {
            tarea.marcarIncumplida();
            tareas.save(tarea);
            objetivos.findById(Objects.requireNonNull(tarea.getObjetivoId())).ifPresent(objetivo -> {
                long total = Math.max(1, tareas.countByObjetivoId(objetivo.getId()));
                objetivo.ajustarPreparacion(-(100.0 / total) * 0.5);
                objetivos.save(objetivo);
            });
        }
        return vencidas.size();
    }

    // ------------------------------------------------------------------
    // Apoyo
    // ------------------------------------------------------------------

    private void recalcularPreparacion(Objetivo objetivo) {
        long total = Math.max(1, tareas.countByObjetivoId(objetivo.getId()));
        long cumplidas = tareas.countByObjetivoIdAndEstado(objetivo.getId(),
                Enums.EstadoTarea.CUMPLIDA);
        objetivo.setNivelPreparacion(Math.min(100.0, cumplidas * 100.0 / total));
        objetivos.save(objetivo);
    }

    /** Total de tareas cumplidas por el usuario en todos sus objetivos. */
    public long contarTareasCumplidas(Long usuarioId) {
        long total = 0;
        for (Objetivo objetivo : objetivos
                .findByUsuarioIdAndEliminadoFalseOrderByFechaLimiteAsc(usuarioId)) {
            total += tareas.countByObjetivoIdAndEstado(objetivo.getId(),
                    Enums.EstadoTarea.CUMPLIDA);
        }
        return total;
    }

    /**
     * Racha de tareas cumplidas en dias consecutivos recientes.
     * Sirve para los logros de racha y para las entregas del refugio.
     */
    public int calcularRacha(Long usuarioId) {
        List<LocalDate> dias = new ArrayList<>();
        for (Objetivo objetivo : objetivos
                .findByUsuarioIdAndEliminadoFalseOrderByFechaLimiteAsc(usuarioId)) {
            for (Tarea tarea : tareas.findByObjetivoIdAndEstado(objetivo.getId(),
                    Enums.EstadoTarea.CUMPLIDA)) {
                if (tarea.getFechaCumplimiento() != null) {
                    dias.add(tarea.getFechaCumplimiento()
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate());
                }
            }
        }
        if (dias.isEmpty()) {
            return 0;
        }
        LocalDate cursor = LocalDate.now();
        if (!dias.contains(cursor)) {
            cursor = cursor.minusDays(1);
            if (!dias.contains(cursor)) {
                return 0;
            }
        }
        int racha = 0;
        while (dias.contains(cursor)) {
            racha++;
            cursor = cursor.minusDays(1);
        }
        return racha;
    }
    private static void validarImagen(String imagen) {
        if (imagen == null) return;
        String png = "data:image/png;base64,";
        String jpeg = "data:image/jpeg;base64,";
        if (imagen.length() <= 350000 && (imagen.startsWith(png) || imagen.startsWith(jpeg))) {
            boolean esPng = imagen.startsWith(png);
            try {
                byte[] datos = java.util.Base64.getDecoder().decode(imagen.substring(
                        esPng ? png.length() : jpeg.length()));
                boolean firmaValida = esPng
                        ? datos.length > 8 && java.util.Arrays.equals(
                                java.util.Arrays.copyOf(datos, 8),
                                new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10})
                        : datos.length > 3 && datos[0] == (byte) 255
                                && datos[1] == (byte) 216 && datos[2] == (byte) 255;
                if (datos.length <= 256 * 1024 && firmaValida) return;
            } catch (IllegalArgumentException ignorada) {
                // Devuelve el mismo error para cualquier adjunto inválido.
            }
        }
        throw ApiException.invalido("Adjunta una imagen PNG o JPEG de hasta 256 KB",
                "imagenEvidencia");
    }
}
