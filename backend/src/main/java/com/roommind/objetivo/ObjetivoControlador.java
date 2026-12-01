package com.roommind.objetivo;

import com.roommind.config.FiltroAutenticacion;
import com.roommind.shared.Enums;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de objetivos, tareas, preparacion y mazmorra
 * (epicas HE-03, HE-08, HE-10-HU01 y HE-11).
 */
@RestController
@RequestMapping("/api")
public class ObjetivoControlador {

    private final ObjetivoServicio objetivos;
    private final TareaServicio tareasServicio;
    private final MazmorraServicio mazmorra;

    public ObjetivoControlador(ObjetivoServicio objetivos, TareaServicio tareasServicio,
                               MazmorraServicio mazmorra) {
        this.objetivos = objetivos;
        this.tareasServicio = tareasServicio;
        this.mazmorra = mazmorra;
    }

    // --- Cuerpos de peticion ---

    public record PeticionCrear(String titulo, String descripcion, String categoriaCodigo,
                                LocalDate fechaLimite,
                                List<ObjetivoServicio.DefinicionTarea> tareas) {
    }

    public record PeticionEditar(String titulo, String descripcion, LocalDate fechaLimite) {
    }

    public record PeticionCompletar(String evidencia, String imagenEvidencia) {
    }

    public record PeticionTarea(String titulo, Enums.Periodicidad periodicidad,
                                Integer experienciaBase) {
    }

    public record PeticionReintento(LocalDate fechaLimite) {
    }

    public record PeticionPrevisualizar(String categoriaCodigo, LocalDate fechaLimite,
                                        List<ObjetivoServicio.DefinicionTarea> tareas) {
    }

    // ------------------------------------------------------------------
    // Objetivos
    // ------------------------------------------------------------------

    /** HE-03-HU01 y HE-08-HU01: crear objetivo con su plan de tareas. */
    @PostMapping("/objetivos")
    public ResponseEntity<Map<String, Object>> crear(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @RequestBody PeticionCrear peticion) {
        Objetivo objetivo = objetivos.crear(usuarioId, peticion.titulo(), peticion.descripcion(),
                peticion.categoriaCodigo(), peticion.fechaLimite(), peticion.tareas());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(objetivos.detalle(usuarioId, objetivo.getId()));
    }

    /** HE-03-HU07 y HE-11-HU04: listado con filtros por estado y categoria. */
    @GetMapping("/objetivos")
    public List<Map<String, Object>> listar(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @RequestParam(required = false) Enums.EstadoObjetivo estado,
            @RequestParam(required = false) String categoria) {
        return objetivos.listar(usuarioId, estado, categoria).stream()
                .map(objetivos::resumen).toList();
    }

    @GetMapping("/objetivos/{id}")
    public Map<String, Object> detalle(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long id) {
        return objetivos.detalle(usuarioId, id);
    }

    /** HE-03-HU03 y HU08: editar nombre, descripcion y fecha limite. */
    @PutMapping("/objetivos/{id}")
    public Map<String, Object> editar(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long id, @RequestBody PeticionEditar peticion) {
        objetivos.editar(usuarioId, id, peticion.titulo(), peticion.descripcion(),
                peticion.fechaLimite());
        return objetivos.detalle(usuarioId, id);
    }

    /** HE-03-HU04: borrado logico, sin recompensas ni efecto en estadisticas. */
    @DeleteMapping("/objetivos/{id}")
    public Map<String, Object> eliminar(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long id) {
        objetivos.eliminar(usuarioId, id);
        return Map.of("mensaje", "El objetivo se elimino. No se otorgaron recompensas ni se "
                + "afectaron tus estadisticas.");
    }

    /** HE-03-HU02: vista previa de la dificultad calculada automaticamente. */
    @PostMapping("/objetivos/dificultad")
    public Map<String, Object> previsualizarDificultad(
            @RequestBody PeticionPrevisualizar peticion) {
        return objetivos.previsualizarDificultad(peticion.categoriaCodigo(),
                peticion.fechaLimite(), peticion.tareas());
    }

    /** HE-11-HU02: tareas sugeridas segun la categoria elegida. */
    @GetMapping("/objetivos/sugerencias")
    public List<Map<String, Object>> sugerencias(@RequestParam String categoria) {
        return objetivos.sugerenciasPara(categoria).stream().map(plantilla -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("titulo", plantilla.getTitulo());
            item.put("periodicidad", plantilla.getPeriodicidad());
            item.put("experienciaBase", plantilla.getExperienciaBase());
            return item;
        }).toList();
    }

    // ------------------------------------------------------------------
    // Tareas
    // ------------------------------------------------------------------

    /** HE-03-HU05: agregar una sub-mision a un objetivo existente. */
    @PostMapping("/objetivos/{id}/tareas")
    public List<Map<String, Object>> agregarTarea(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long id, @RequestBody PeticionTarea peticion) {
        return tareasServicio.agregarTarea(usuarioId, id, peticion.titulo(),
                peticion.periodicidad(), peticion.experienciaBase());
    }

    @PostMapping("/objetivos/{id}/tareas/{tareaId}/extender")
    public Map<String, Object> extenderTarea(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long id, @PathVariable Long tareaId) {
        tareasServicio.extenderTareaDiaria(usuarioId, id, tareaId);
        return objetivos.detalle(usuarioId, id);
    }

    @DeleteMapping("/objetivos/{id}/tareas/{tareaId}")
    public Map<String, Object> eliminarTarea(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long id, @PathVariable Long tareaId) {
        tareasServicio.eliminarTarea(usuarioId, id, tareaId);
        return Map.of("mensaje", "Tarea eliminada del plan.");
    }

    /** HE-10-HU01: requisitos para dar la tarea por finalizada. */
    @GetMapping("/tareas/{tareaId}/requisitos")
    public Map<String, Object> requisitos(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long tareaId) {
        return tareasServicio.requisitos(usuarioId, tareaId);
    }

    /** HE-08-HU02 y HE-10-HU02: registrar el cumplimiento con su confirmacion. */
    @PatchMapping("/tareas/{tareaId}/completar")
    public TareaServicio.ResultadoCumplimiento completar(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long tareaId,
            @RequestBody(required = false) PeticionCompletar peticion) {
        String evidencia = peticion == null ? null : peticion.evidencia();
        return tareasServicio.completar(usuarioId, tareaId, evidencia,
                peticion == null ? null : peticion.imagenEvidencia());
    }

    // ------------------------------------------------------------------
    // Preparacion y mazmorra
    // ------------------------------------------------------------------

    /** HE-08-HU03: nivel de preparacion y dificultad estimada. */
    @GetMapping("/objetivos/{id}/preparacion")
    public Map<String, Object> preparacion(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long id) {
        return tareasServicio.preparacion(usuarioId, id);
    }

    /** HE-08-HU04: estado de la puerta de la mazmorra. */
    @GetMapping("/objetivos/{id}/mazmorra")
    public Map<String, Object> puerta(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long id) {
        return mazmorra.estadoPuerta(usuarioId, id);
    }

    /** HE-08-HU05 y HU06: enfrentar la mazmorra y conocer el desenlace. */
    @PostMapping("/objetivos/{id}/mazmorra/enfrentar")
    public MazmorraServicio.Resultado enfrentar(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long id) {
        return mazmorra.enfrentar(usuarioId, id);
    }

    /** HE-08-HU07: reintentar definiendo un nuevo plazo de preparacion. */
    @PostMapping("/objetivos/{id}/reintento")
    public Map<String, Object> reintentar(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long id, @RequestBody PeticionReintento peticion) {
        return mazmorra.reintentar(usuarioId, id, peticion.fechaLimite());
    }

    @GetMapping("/objetivos/{id}/intentos")
    public List<IntentoMazmorra> intentos(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long id) {
        return mazmorra.historial(usuarioId, id);
    }
}
