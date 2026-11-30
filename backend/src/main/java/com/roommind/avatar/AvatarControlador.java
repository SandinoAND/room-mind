package com.roommind.avatar;

import com.roommind.config.FiltroAutenticacion;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints del avatar (epica HE-02). */
@RestController
@RequestMapping("/api/avatares")
public class AvatarControlador {

    private final AvatarServicio servicio;

    public AvatarControlador(AvatarServicio servicio) {
        this.servicio = servicio;
    }

    public record PeticionAvatar(String nombre, String claseCodigo, String tonoPiel,
                                 String colorCabello, String colorOjos, String rasgo) {
    }

    /** Catalogo de apariencias y clases para la pantalla de creacion. */
    @GetMapping("/opciones")
    public Map<String, Object> opciones() {
        return servicio.opciones();
    }

    @GetMapping("/me")
    public Map<String, Object> miAvatar(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return servicio.vista(usuarioId);
    }

    /** HE-02-HU01 y HU02: guardar apariencia y clase elegidas. */
    @PostMapping
    public Map<String, Object> crear(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @RequestBody PeticionAvatar peticion) {
        servicio.personalizar(usuarioId, peticion.nombre(), peticion.claseCodigo(),
                peticion.tonoPiel(), peticion.colorCabello(), peticion.colorOjos(),
                peticion.rasgo());
        return servicio.vista(usuarioId);
    }

    @PutMapping("/me")
    public Map<String, Object> actualizar(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @RequestBody PeticionAvatar peticion) {
        servicio.personalizar(usuarioId, peticion.nombre(), peticion.claseCodigo(),
                peticion.tonoPiel(), peticion.colorCabello(), peticion.colorOjos(),
                peticion.rasgo());
        return servicio.vista(usuarioId);
    }

    /** HE-02-HU05: historial de evolucion. */
    @GetMapping("/me/historial")
    public List<HistorialAvatar> historial(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return servicio.historial(usuarioId);
    }
}
