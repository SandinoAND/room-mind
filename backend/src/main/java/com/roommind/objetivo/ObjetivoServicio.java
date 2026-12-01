package com.roommind.objetivo;

import java.util.Objects;

import com.roommind.catalogo.CategoriaObjetivo;
import com.roommind.catalogo.CategoriaObjetivoRepositorio;
import com.roommind.catalogo.NivelDificultad;
import com.roommind.catalogo.NivelDificultadRepositorio;
import com.roommind.catalogo.PlantillaTarea;
import com.roommind.catalogo.PlantillaTareaRepositorio;
import com.roommind.shared.ApiException;
import com.roommind.shared.Enums;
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
 * Gestion de objetivos como misiones con enemigo asociado
 * (epicas HE-03, HE-08-HU01 y HE-11).
 *
 * <p>Al crear un objetivo el sistema calcula su dificultad de forma automatica,
 * genera el enemigo y la mazmorra a partir de las plantillas de la categoria, y
 * despliega el plan de tareas en periodos concretos hasta la fecha limite.</p>
 */
@Service
public class ObjetivoServicio {

    /** Tope de repeticiones por cada tarea definida, para no generar planes absurdos. */
    private static final int MAX_REPETICIONES_POR_TAREA = 60;

    /** Tope total de tareas de un objetivo. */
    private static final int MAX_TAREAS_OBJETIVO = 200;

    private final ObjetivoRepositorio objetivos;
    private final TareaRepositorio tareas;
    private final IntentoMazmorraRepositorio intentos;
    private final CategoriaObjetivoRepositorio categorias;
    private final NivelDificultadRepositorio dificultades;
    private final PlantillaTareaRepositorio plantillas;

    public ObjetivoServicio(ObjetivoRepositorio objetivos, TareaRepositorio tareas,
                            IntentoMazmorraRepositorio intentos,
                            CategoriaObjetivoRepositorio categorias,
                            NivelDificultadRepositorio dificultades,
                            PlantillaTareaRepositorio plantillas) {
        this.objetivos = objetivos;
        this.tareas = tareas;
        this.intentos = intentos;
        this.categorias = categorias;
        this.dificultades = dificultades;
        this.plantillas = plantillas;
    }

    /** Definicion de una tarea tal como la envia el frontend al crear el objetivo. */
    public record DefinicionTarea(String titulo, Enums.Periodicidad periodicidad,
                                  Integer experienciaBase) {
    }

    // ------------------------------------------------------------------
    // HE-03-HU01 y HE-08-HU01: creacion
    // ------------------------------------------------------------------

    @Transactional
    public Objetivo crear(Long usuarioId, String titulo, String descripcion,
                          String categoriaCodigo, LocalDate fechaLimite,
                          List<DefinicionTarea> definiciones) {

        if (titulo == null || titulo.isBlank()) {
            throw ApiException.invalido("El nombre del objetivo es obligatorio", "titulo");
        }
        // HE-11-HU01 CA-01: la categoria es obligatoria.
        CategoriaObjetivo categoria = categorias.findById(
                        categoriaCodigo == null ? "" : categoriaCodigo)
                .orElseThrow(() -> ApiException.invalido(
                        "Debes elegir una de las categorias disponibles", "categoriaCodigo"));

        // HE-08-HU01 CA-02: la fecha limite debe ser futura.
        LocalDate hoy = LocalDate.now();
        if (fechaLimite == null || !fechaLimite.isAfter(hoy)) {
            throw ApiException.invalido(
                    "La fecha limite debe ser posterior a hoy", "fechaLimite");
        }
        // HE-08-HU01 CA-03: debe desglosarse en al menos una tarea.
        if (definiciones == null || definiciones.isEmpty()) {
            throw ApiException.invalido(
                    "Debes desglosar el objetivo en al menos una tarea", "tareas");
        }

        long dias = ChronoUnit.DAYS.between(hoy, fechaLimite);
        String dificultadCodigo = calcularDificultad(categoria, definiciones, dias);

        String enemigoNombre = categoria.getPlantillaNombreEnemigo()
                .replace("{objetivo}", titulo.trim());
        Objetivo objetivo = new Objetivo(usuarioId, titulo.trim(),
                descripcion == null ? "" : descripcion.trim(), categoria.getCodigo(),
                dificultadCodigo, fechaLimite, enemigoNombre,
                categoria.getPlantillaBiografiaEnemigo(), categoria.getAmbienteMazmorra());

        // El nivel de la montana crece con los objetivos ya registrados (HE-04-HU02).
        long yaRegistrados = objetivos.countByUsuarioIdAndEliminadoFalse(usuarioId);
        objetivo.setNivelMontana((int) Math.min(6, yaRegistrados + 1));
        objetivo.setMapaX(ubicacionPseudoAleatoria(titulo, 17, 15, 85));
        objetivo.setMapaY(ubicacionPseudoAleatoria(titulo, 29, 20, 80));
        objetivos.save(objetivo);

        generarTareas(objetivo, definiciones, hoy, fechaLimite,
                categoria.isRequiereEvidencia());
        return objetivo;
    }

    /**
     * Despliega cada definicion de tarea en sus repeticiones concretas desde hoy
     * hasta la fecha limite, respetando su periodicidad.
     */
    private void generarTareas(Objetivo objetivo, List<DefinicionTarea> definiciones,
                               LocalDate hoy, LocalDate fechaLimite, boolean requiereEvidencia) {
        List<Tarea> aGuardar = new ArrayList<>();
        int secuencia = 1;

        for (DefinicionTarea definicion : definiciones) {
            if (definicion.titulo() == null || definicion.titulo().isBlank()) {
                throw ApiException.invalido("Cada tarea necesita un titulo", "tareas");
            }
            Enums.Periodicidad periodicidad = definicion.periodicidad() == null
                    ? Enums.Periodicidad.SEMANAL : definicion.periodicidad();
            int experiencia = definicion.experienciaBase() == null
                    ? experienciaSugerida(periodicidad) : definicion.experienciaBase();

            LocalDate inicio = hoy;
            int repeticiones = 0;
            while (!inicio.isAfter(fechaLimite)
                    && repeticiones < MAX_REPETICIONES_POR_TAREA
                    && aGuardar.size() < MAX_TAREAS_OBJETIVO) {

                LocalDate fin = inicio.plusDays(periodicidad.getDias() - 1L);
                if (fin.isAfter(fechaLimite)) {
                    fin = fechaLimite;
                }
                aGuardar.add(new Tarea(objetivo.getId(), definicion.titulo().trim(),
                        periodicidad, inicio, fin, experiencia, requiereEvidencia, secuencia++));
                inicio = fin.plusDays(1);
                repeticiones++;
            }
        }
        tareas.saveAll(aGuardar);
    }

    private static int experienciaSugerida(Enums.Periodicidad periodicidad) {
        return switch (periodicidad) {
            case DIARIA -> 12;
            case SEMANAL -> 30;
            case MENSUAL -> 55;
        };
    }

    // ------------------------------------------------------------------
    // HE-03-HU02: calculo automatico de dificultad
    // ------------------------------------------------------------------

    /**
     * Calcula la dificultad combinando tres factores: la dificultad base de la
     * categoria, la intensidad semanal del plan de tareas y el horizonte de
     * tiempo que habra que sostener el esfuerzo.
     */
    public String calcularDificultad(CategoriaObjetivo categoria,
                                     List<DefinicionTarea> definiciones, long dias) {
        double tareasPorSemana = 0;
        for (DefinicionTarea definicion : definiciones) {
            Enums.Periodicidad periodicidad = definicion.periodicidad() == null
                    ? Enums.Periodicidad.SEMANAL : definicion.periodicidad();
            tareasPorSemana += 7.0 / periodicidad.getDias();
        }

        double porBase = categoria.getDificultadBase() * 0.5;          // hasta 50
        double porIntensidad = Math.min(32, tareasPorSemana * 4.5);    // hasta 32
        double porHorizonte = Math.min(18, (dias / 14.0) * 3.0);       // hasta 18
        double puntaje = porBase + porIntensidad + porHorizonte;

        List<NivelDificultad> escala = dificultades.findAllByOrderByOrdenAsc();
        if (escala.isEmpty()) {
            return "NORMAL";
        }
        // Reparte el puntaje 0-100 entre los niveles disponibles.
        int indice = (int) Math.floor(puntaje / (100.0 / escala.size()));
        indice = Math.max(0, Math.min(escala.size() - 1, indice));
        return escala.get(indice).getCodigo();
    }

    /** Vista previa de la dificultad antes de guardar, para el formulario. */
    public Map<String, Object> previsualizarDificultad(String categoriaCodigo,
                                                       LocalDate fechaLimite,
                                                       List<DefinicionTarea> definiciones) {
        CategoriaObjetivo categoria = categorias.findById(
                        categoriaCodigo == null ? "" : categoriaCodigo)
                .orElseThrow(() -> ApiException.invalido(
                        "Debes elegir una categoria", "categoriaCodigo"));
        long dias = fechaLimite == null ? 30
                : Math.max(1, ChronoUnit.DAYS.between(LocalDate.now(), fechaLimite));
        String codigo = calcularDificultad(categoria,
                definiciones == null ? List.of() : definiciones, dias);
        NivelDificultad nivel = dificultades.findById(Objects.requireNonNull(codigo)).orElse(null);

        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("codigo", codigo);
        salida.put("nombre", nivel == null ? codigo : nivel.getNombre());
        salida.put("color", nivel == null ? "#e3b341" : nivel.getColor());
        salida.put("multiplicador",
                nivel == null ? 1.0 : nivel.getMultiplicadorExperiencia());
        salida.put("explicacion", "Se calculo con la dificultad base de "
                + categoria.getNombre() + ", la intensidad del plan de tareas y los "
                + dias + " dias disponibles hasta la fecha limite.");
        return salida;
    }

    // ------------------------------------------------------------------
    // HE-11-HU02: tareas sugeridas
    // ------------------------------------------------------------------

    public List<PlantillaTarea> sugerenciasPara(String categoriaCodigo) {
        return plantillas.findByCategoriaCodigo(categoriaCodigo);
    }

    // ------------------------------------------------------------------
    // HE-03-HU03, HU04, HU07, HU08 y HE-11-HU04: edicion, borrado y listados
    // ------------------------------------------------------------------

    @Transactional
    public Objetivo editar(Long usuarioId, Long objetivoId, String titulo, String descripcion,
                           LocalDate fechaLimite) {
        Objetivo objetivo = obtener(usuarioId, objetivoId);
        if (!objetivo.admiteEdicion()) {
            throw ApiException.conflicto(
                    "Este objetivo ya se resolvio. Crea uno nuevo si deseas repetirlo", "estado");
        }
        if (titulo != null && !titulo.isBlank()) {
            objetivo.setTitulo(titulo.trim());
            categorias.findById(Objects.requireNonNull(objetivo.getCategoriaCodigo())).ifPresent(categoria ->
                    objetivo.setEnemigoNombre(categoria.getPlantillaNombreEnemigo()
                            .replace("{objetivo}", titulo.trim())));
        }
        if (descripcion != null) {
            objetivo.setDescripcion(descripcion.trim());
        }
        if (fechaLimite != null) {
            if (!fechaLimite.isAfter(LocalDate.now())) {
                throw ApiException.invalido(
                        "La fecha limite debe ser posterior a hoy", "fechaLimite");
            }
            objetivo.setFechaLimite(fechaLimite);
        }
        // El progreso ya registrado nunca se altera al editar (HE-03-HU03 CA-01).
        return objetivos.save(objetivo);
    }

    /** Borrado logico: no otorga recompensas ni afecta estadisticas (HE-03-HU04). */
    @Transactional
    public void eliminar(Long usuarioId, Long objetivoId) {
        Objetivo objetivo = obtener(usuarioId, objetivoId);
        objetivo.setEliminado(true);
        objetivos.save(objetivo);
    }

    public List<Objetivo> listar(Long usuarioId, Enums.EstadoObjetivo estado,
                                 String categoriaCodigo) {
        if (estado != null) {
            return objetivos.findByUsuarioIdAndEstadoAndEliminadoFalse(usuarioId, estado);
        }
        if (categoriaCodigo != null && !categoriaCodigo.isBlank()) {
            return objetivos.findByUsuarioIdAndCategoriaCodigoAndEliminadoFalse(
                    usuarioId, categoriaCodigo);
        }
        return objetivos.findByUsuarioIdAndEliminadoFalseOrderByFechaLimiteAsc(usuarioId);
    }

    public Objetivo obtener(Long usuarioId, Long objetivoId) {
        return objetivos.findByIdAndUsuarioIdAndEliminadoFalse(objetivoId, usuarioId)
                .orElseThrow(() -> ApiException.noEncontrado("El objetivo"));
    }

    // ------------------------------------------------------------------
    // Vistas para el frontend
    // ------------------------------------------------------------------

    /** Resumen de un objetivo para listados y para el mapa. */
    public Map<String, Object> resumen(Objetivo objetivo) {
        long total = tareas.countByObjetivoId(objetivo.getId());
        long cumplidas = tareas.countByObjetivoIdAndEstado(objetivo.getId(),
                Enums.EstadoTarea.CUMPLIDA);
        LocalDate hoy = LocalDate.now();
        long diasRestantes = objetivo.diasRestantes(hoy);

        Optional<CategoriaObjetivo> categoria = categorias.findById(Objects.requireNonNull(objetivo.getCategoriaCodigo()));
        Optional<NivelDificultad> dificultad = dificultades.findById(
                Objects.requireNonNull(objetivo.getDificultadCodigo()));

        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("id", objetivo.getId());
        salida.put("titulo", objetivo.getTitulo());
        salida.put("descripcion", objetivo.getDescripcion());
        salida.put("estado", objetivo.getEstado());
        salida.put("estadoEtiqueta", objetivo.getEstado().getEtiqueta());
        salida.put("categoriaCodigo", objetivo.getCategoriaCodigo());
        salida.put("categoriaNombre", categoria.map(valor -> valor.getNombre())
                .orElse(objetivo.getCategoriaCodigo()));
        salida.put("categoriaIcono", categoria.map(valor -> valor.getIcono()).orElse("?"));
        salida.put("categoriaColor", categoria.map(valor -> valor.getColor())
                .orElse("#58a6ff"));
        salida.put("dificultadCodigo", objetivo.getDificultadCodigo());
        salida.put("dificultadNombre", dificultad.map(valor -> valor.getNombre())
                .orElse(objetivo.getDificultadCodigo()));
        salida.put("dificultadColor", dificultad.map(valor -> valor.getColor())
                .orElse("#e3b341"));
        salida.put("fechaLimite", objetivo.getFechaLimite());
        salida.put("fechaCreacion", objetivo.getFechaCreacion());
        salida.put("diasRestantes", diasRestantes);
        // HE-03-HU08 CA-02: alerta visual de vencimiento proximo.
        salida.put("proximoAVencer", diasRestantes >= 0 && diasRestantes <= 3
                && objetivo.getEstado() == Enums.EstadoObjetivo.PREPARACION);
        salida.put("tareasTotales", total);
        salida.put("tareasCumplidas", cumplidas);
        salida.put("progreso", total == 0 ? 0 : (int) Math.round(cumplidas * 100.0 / total));
        salida.put("nivelPreparacion", (int) Math.round(objetivo.getNivelPreparacion()));
        salida.put("enemigoNombre", objetivo.getEnemigoNombre());
        salida.put("ambienteMazmorra", objetivo.getAmbienteMazmorra());
        salida.put("nivelMontana", objetivo.getNivelMontana());
        salida.put("mapaX", objetivo.getMapaX());
        salida.put("mapaY", objetivo.getMapaY());
        salida.put("intentos", objetivo.getIntentos());
        return salida;
    }

    /** Detalle completo: incluye tareas, biografia del enemigo e historial. */
    public Map<String, Object> detalle(Long usuarioId, Long objetivoId) {
        Objetivo objetivo = obtener(usuarioId, objetivoId);
        Map<String, Object> salida = new LinkedHashMap<>(resumen(objetivo));
        salida.put("enemigoBiografia", objetivo.getEnemigoBiografia());
        salida.put("tareas", tareas.findByObjetivoIdOrderBySecuenciaAsc(objetivoId)
                .stream().map(this::vistaTarea).toList());
        salida.put("intentos", intentos.findByObjetivoIdOrderByNumeroAsc(objetivoId));
        salida.put("numeroIntentos", objetivo.getIntentos());
        return salida;
    }

    public Map<String, Object> vistaTarea(Tarea tarea) {
        LocalDate hoy = LocalDate.now();
        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("id", tarea.getId());
        salida.put("titulo", tarea.getTitulo());
        salida.put("periodicidad", tarea.getPeriodicidad());
        salida.put("estado", tarea.getEstado());
        salida.put("periodoInicio", tarea.getPeriodoInicio());
        salida.put("periodoFin", tarea.getPeriodoFin());
        salida.put("experienciaBase", tarea.getExperienciaBase());
        salida.put("fechaCumplimiento", tarea.getFechaCumplimiento());
        salida.put("evidencia", tarea.getEvidencia());
        salida.put("imagenEvidencia", tarea.getImagenEvidencia());
        salida.put("requiereEvidencia", tarea.isRequiereEvidencia());
        salida.put("secuencia", tarea.getSecuencia());
        salida.put("dentroDePeriodo", tarea.dentroDePeriodo(hoy));
        salida.put("esDeHoy", tarea.dentroDePeriodo(hoy)
                && tarea.getEstado() == Enums.EstadoTarea.PENDIENTE);
        return salida;
    }

    /** Dispersa los objetivos por el mapa de forma estable para cada titulo. */
    private static int ubicacionPseudoAleatoria(String semilla, int factor, int min, int max) {
        int hash = Math.abs((semilla + factor).hashCode());
        return min + (hash % Math.max(1, (max - min)));
    }
}
