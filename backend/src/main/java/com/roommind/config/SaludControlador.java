package com.roommind.config;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint publico para comprobar que la API esta en pie. */
@RestController
@RequestMapping("/api/salud")
public class SaludControlador {

    @GetMapping
    public Map<String, Object> salud() {
        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("aplicacion", "Room Mind API");
        salida.put("version", "1.0.0");
        salida.put("estado", "en linea");
        salida.put("instante", Instant.now().toString());
        return salida;
    }
}
