package com.roommind.refugio;

import com.roommind.catalogo.Caido;
import com.roommind.config.FiltroAutenticacion;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints del refugio y sus personajes de apoyo (epica HE-09). */
@RestController
@RequestMapping("/api/refugio")
public class RefugioControlador {

    private final RefugioServicio servicio;

    public RefugioControlador(RefugioServicio servicio) {
        this.servicio = servicio;
    }

    /** HE-09-HU01: escena del refugio con los personajes disponibles. */
    @GetMapping
    public Map<String, Object> escena(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return servicio.escena(usuarioId);
    }

    /** HE-09-HU02 y HU03: conversar y, si corresponde, recibir un item. */
    @PostMapping("/personajes/{codigo}/conversar")
    public Map<String, Object> conversar(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @PathVariable String codigo) {
        return servicio.conversar(usuarioId, codigo);
    }

    /** HE-09-HU04: galeria de los caidos en la montana. */
    @GetMapping("/caidos")
    public List<Caido> caidos() {
        return servicio.caidos();
    }
}
