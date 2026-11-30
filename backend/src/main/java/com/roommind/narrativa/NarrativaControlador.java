package com.roommind.narrativa;

import com.roommind.config.FiltroAutenticacion;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints de narrativa, montana sagrada y mapa del mundo (epica HE-04). */
@RestController
@RequestMapping("/api/narrativa")
public class NarrativaControlador {

    private final NarrativaServicio servicio;

    public NarrativaControlador(NarrativaServicio servicio) {
        this.servicio = servicio;
    }

    /** HE-04-HU01: biblioteca de fragmentos, revelados y sellados. */
    @GetMapping("/historia")
    public List<Map<String, Object>> historia(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return servicio.biblioteca(usuarioId);
    }

    /** HE-04-HU02: la montana sagrada con un nivel por objetivo. */
    @GetMapping("/montana")
    public Map<String, Object> montana(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return servicio.montana(usuarioId);
    }

    /** HE-04-HU03: mapa del mundo con las misiones activas. */
    @GetMapping("/mapa")
    public List<Map<String, Object>> mapa(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return servicio.mapa(usuarioId);
    }
}
