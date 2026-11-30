package com.roommind.honestidad;

import com.roommind.config.FiltroAutenticacion;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints de revision de sospechas y del evento del dios de las mentiras (HE-10). */
@RestController
@RequestMapping("/api/honestidad")
public class HonestidadControlador {

    private final HonestidadServicio servicio;

    public HonestidadControlador(HonestidadServicio servicio) {
        this.servicio = servicio;
    }

    /**
     * @param reconoce true si el usuario acepta que el registro no era real
     */
    public record PeticionRevision(boolean reconoce, String comentario) {
    }

    /** HE-10-HU04: sospechas abiertas que esperan respuesta del usuario. */
    @GetMapping("/sospechas/pendientes")
    public List<Map<String, Object>> pendientes(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return vistas(servicio.pendientes(usuarioId));
    }

    @GetMapping("/sospechas")
    public List<Map<String, Object>> historial(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return vistas(servicio.listar(usuarioId));
    }

    /** HE-10-HU04 y HU05: el usuario revisa y confirma o corrige su registro. */
    @PostMapping("/sospechas/{id}/revisar")
    public Map<String, Object> revisar(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long id, @RequestBody PeticionRevision peticion) {
        return servicio.responder(usuarioId, id, peticion.reconoce(), peticion.comentario());
    }

    private List<Map<String, Object>> vistas(List<Sospecha> sospechas) {
        List<Map<String, Object>> salida = new ArrayList<>();
        for (Sospecha sospecha : sospechas) {
            Map<String, Object> vista = new LinkedHashMap<>();
            vista.put("id", sospecha.getId());
            vista.put("regla", sospecha.getRegla());
            vista.put("motivo", sospecha.getMotivo());
            vista.put("evidencia", sospecha.getEvidencia());
            vista.put("estado", sospecha.getEstado());
            vista.put("fechaDeteccion", sospecha.getFechaDeteccion());
            vista.put("fechaLimiteRespuesta", sospecha.getFechaLimiteRespuesta());
            vista.put("horasParaResponder", servicio.horasParaResponder(sospecha));
            vista.put("experienciaRevertida", sospecha.getExperienciaRevertida());
            vista.put("objetivoId", sospecha.getObjetivoId());
            vista.put("tareaId", sospecha.getTareaId());
            vista.put("aviso", "El sistema no aplica ningun castigo hasta que confirmes o "
                    + "venza el plazo de revision.");
            salida.add(vista);
        }
        return salida;
    }
}
