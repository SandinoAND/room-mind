package com.roommind.narrativa;

import com.roommind.catalogo.FragmentoLore;
import com.roommind.catalogo.FragmentoLoreRepositorio;
import com.roommind.objetivo.Objetivo;
import com.roommind.objetivo.ObjetivoRepositorio;
import com.roommind.shared.Enums;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Narrativa y mitologia del mundo (epica HE-04).
 *
 * <p>Los fragmentos de historia no se regalan: se desbloquean al superar una
 * mazmorra, y quedan guardados en la biblioteca para releerlos cuando el
 * jugador quiera.</p>
 */
@Service
public class NarrativaServicio {

    private final FragmentoLoreRepositorio catalogo;
    private final FragmentoDesbloqueadoRepositorio desbloqueados;
    private final ObjetivoRepositorio objetivos;

    public NarrativaServicio(FragmentoLoreRepositorio catalogo,
                             FragmentoDesbloqueadoRepositorio desbloqueados,
                             ObjetivoRepositorio objetivos) {
        this.catalogo = catalogo;
        this.desbloqueados = desbloqueados;
        this.objetivos = objetivos;
    }

    /**
     * Desbloquea el siguiente fragmento todavia no revelado (HE-04-HU01).
     *
     * @return el codigo del fragmento desbloqueado, o {@code null} si el jugador
     *         ya revelo toda la historia disponible.
     */
    @Transactional
    public String desbloquearSiguiente(Long usuarioId, Long objetivoId) {
        Optional<FragmentoLore> siguiente = catalogo.findAllByOrderByOrdenAsc().stream()
                .filter(f -> !desbloqueados.existsByUsuarioIdAndLoreCodigo(
                        usuarioId, f.getCodigo()))
                .findFirst();
        if (siguiente.isEmpty()) {
            return null;
        }
        desbloqueados.save(new FragmentoDesbloqueado(usuarioId,
                siguiente.get().getCodigo(), objetivoId));
        return siguiente.get().getCodigo();
    }

    /**
     * Biblioteca de historia: muestra los fragmentos revelados completos y los
     * pendientes solo como silueta, para que se note que falta camino.
     */
    public List<Map<String, Object>> biblioteca(Long usuarioId) {
        Set<String> revelados = desbloqueados
                .findByUsuarioIdOrderByFechaDesbloqueoAsc(usuarioId).stream()
                .map(FragmentoDesbloqueado::getLoreCodigo)
                .collect(Collectors.toSet());

        List<Map<String, Object>> salida = new ArrayList<>();
        for (FragmentoLore fragmento : catalogo.findAllByOrderByOrdenAsc()) {
            boolean abierto = revelados.contains(fragmento.getCodigo());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("codigo", fragmento.getCodigo());
            item.put("orden", fragmento.getOrden());
            item.put("nivelMontana", fragmento.getNivelMontana());
            item.put("desbloqueado", abierto);
            item.put("titulo", abierto ? fragmento.getTitulo() : "Fragmento sellado");
            item.put("cuerpo", abierto ? fragmento.getCuerpo()
                    : "Este fragmento se revelara cuando superes una mazmorra mas.");
            salida.add(item);
        }
        return salida;
    }

    /**
     * Montana sagrada: un nivel por cada objetivo, indicando cuales ya fueron
     * superados y cual esta en curso (HE-04-HU02).
     */
    public Map<String, Object> montana(Long usuarioId) {
        List<Objetivo> todos = objetivos
                .findByUsuarioIdAndEliminadoFalseOrderByFechaLimiteAsc(usuarioId);

        List<Map<String, Object>> niveles = new ArrayList<>();
        for (Objetivo objetivo : todos) {
            Map<String, Object> nivel = new LinkedHashMap<>();
            nivel.put("objetivoId", objetivo.getId());
            nivel.put("nivelMontana", objetivo.getNivelMontana());
            nivel.put("titulo", objetivo.getTitulo());
            nivel.put("enemigo", objetivo.getEnemigoNombre());
            nivel.put("ambiente", objetivo.getAmbienteMazmorra());
            nivel.put("estado", objetivo.getEstado());
            nivel.put("superado", objetivo.getEstado() == Enums.EstadoObjetivo.SUPERADO);
            nivel.put("enCurso", objetivo.getEstado() == Enums.EstadoObjetivo.PREPARACION
                    || objetivo.getEstado() == Enums.EstadoObjetivo.MAZMORRA_DISPONIBLE);
            nivel.put("fallido", objetivo.getEstado() == Enums.EstadoObjetivo.FALLIDO);
            nivel.put("nivelPreparacion", (int) Math.round(objetivo.getNivelPreparacion()));
            niveles.add(nivel);
        }

        long superados = todos.stream()
                .filter(o -> o.getEstado() == Enums.EstadoObjetivo.SUPERADO).count();

        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("niveles", niveles);
        salida.put("alturaAlcanzada", superados);
        salida.put("totalNiveles", todos.size());
        salida.put("fragmentosRevelados",
                desbloqueados.findByUsuarioIdOrderByFechaDesbloqueoAsc(usuarioId).size());
        salida.put("fragmentosTotales", catalogo.count());
        return salida;
    }

    /**
     * Mapa del mundo con un icono por cada mision activa (HE-04-HU03).
     * Las coordenadas son relativas, no geograficas reales.
     */
    public List<Map<String, Object>> mapa(Long usuarioId) {
        List<Map<String, Object>> salida = new ArrayList<>();
        for (Objetivo objetivo : objetivos
                .findByUsuarioIdAndEliminadoFalseOrderByFechaLimiteAsc(usuarioId)) {
            if (objetivo.getEstado() == Enums.EstadoObjetivo.SUPERADO) {
                continue;
            }
            Map<String, Object> punto = new LinkedHashMap<>();
            punto.put("objetivoId", objetivo.getId());
            punto.put("titulo", objetivo.getTitulo());
            punto.put("enemigo", objetivo.getEnemigoNombre());
            punto.put("ambiente", objetivo.getAmbienteMazmorra());
            punto.put("estado", objetivo.getEstado());
            punto.put("categoriaCodigo", objetivo.getCategoriaCodigo());
            punto.put("x", objetivo.getMapaX());
            punto.put("y", objetivo.getMapaY());
            salida.add(punto);
        }
        return salida;
    }
}
