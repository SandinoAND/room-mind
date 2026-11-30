package com.roommind.catalogo;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Catalogos de solo lectura que el frontend necesita para armar los
 * formularios: clases de avatar, dificultades, categorias, items y logros.
 * Son publicos porque no contienen datos de ningun jugador.
 */
@RestController
@RequestMapping("/api/catalogos")
public class CatalogoControlador {

    private final ClaseAvatarRepositorio clases;
    private final NivelDificultadRepositorio dificultades;
    private final CategoriaObjetivoRepositorio categorias;
    private final ItemCatalogoRepositorio items;
    private final LogroCatalogoRepositorio logros;
    private final PlantillaTareaRepositorio plantillas;
    private final NivelEvolucionRepositorio evoluciones;

    public CatalogoControlador(ClaseAvatarRepositorio clases,
                               NivelDificultadRepositorio dificultades,
                               CategoriaObjetivoRepositorio categorias,
                               ItemCatalogoRepositorio items, LogroCatalogoRepositorio logros,
                               PlantillaTareaRepositorio plantillas,
                               NivelEvolucionRepositorio evoluciones) {
        this.clases = clases;
        this.dificultades = dificultades;
        this.categorias = categorias;
        this.items = items;
        this.logros = logros;
        this.plantillas = plantillas;
        this.evoluciones = evoluciones;
    }

    /** Todo el catalogo en una sola llamada, para cachear al arrancar la app. */
    @GetMapping
    public Map<String, Object> todo() {
        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("clasesAvatar", clases.findAll());
        salida.put("dificultades", dificultades.findAllByOrderByOrdenAsc());
        salida.put("categorias", categorias.findAll());
        salida.put("items", items.findAll());
        salida.put("logros", logros.findAll());
        salida.put("nivelesEvolucion", evoluciones.findAllByOrderByNivelAsc());
        return salida;
    }

    @GetMapping("/categorias")
    public List<CategoriaObjetivo> categorias() {
        return categorias.findAll();
    }

    @GetMapping("/dificultades")
    public List<NivelDificultad> dificultades() {
        return dificultades.findAllByOrderByOrdenAsc();
    }

    @GetMapping("/clases")
    public List<ClaseAvatar> clases() {
        return clases.findAll();
    }

    @GetMapping("/items")
    public List<ItemCatalogo> items() {
        return items.findAll();
    }

    @GetMapping("/logros")
    public List<LogroCatalogo> logros() {
        return logros.findAll();
    }

    /** Tareas sugeridas por categoria (HE-11-HU02). */
    @GetMapping("/plantillas-tarea")
    public List<PlantillaTarea> plantillas(@RequestParam(required = false) String categoria) {
        return categoria == null || categoria.isBlank()
                ? plantillas.findAll() : plantillas.findByCategoriaCodigo(categoria);
    }
}
