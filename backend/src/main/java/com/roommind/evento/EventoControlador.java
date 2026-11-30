package com.roommind.evento;

import com.roommind.config.FiltroAutenticacion;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints de eventos especiales (epica HE-12). */
@RestController
@RequestMapping("/api/eventos")
public class EventoControlador {

    private final EventoServicio servicio;

    public EventoControlador(EventoServicio servicio) {
        this.servicio = servicio;
    }

    public record PeticionRespuesta(boolean participa) {
    }

    /** HE-12-HU01: consulta si aparecio un evento especial. */
    @GetMapping("/pendiente")
    public Map<String, Object> pendiente(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        Map<String, Object> salida = new java.util.LinkedHashMap<>();
        var evento = servicio.evaluarAparicion(usuarioId);
        salida.put("hayEvento", evento.isPresent());
        evento.ifPresent(valor -> salida.put("evento", valor));
        return salida;
    }

    /** HE-12-HU02: participar o rechazar el evento. */
    @PostMapping("/{id}/responder")
    public Map<String, Object> responder(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable Long id, @RequestBody PeticionRespuesta peticion) {
        return servicio.responder(usuarioId, id, peticion.participa());
    }

    /** HE-12-HU03: historial de eventos. */
    @GetMapping("/historial")
    public List<Map<String, Object>> historial(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return servicio.historial(usuarioId);
    }
}
