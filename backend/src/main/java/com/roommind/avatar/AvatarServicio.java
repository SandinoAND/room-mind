package com.roommind.avatar;

import com.roommind.catalogo.ClaseAvatar;
import com.roommind.catalogo.ClaseAvatarRepositorio;
import com.roommind.shared.ApiException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creacion, consulta y evolucion del avatar (epica HE-02).
 */
@Service
public class AvatarServicio {

    private static final List<String> TONOS_PIEL =
            List.of("claro", "medio", "trigueno", "oscuro", "ceniza");
    private static final List<String> COLORES_CABELLO =
            List.of("negro", "castano", "rubio", "rojo", "blanco", "azul");
    private static final List<String> COLORES_OJOS =
            List.of("miel", "verde", "azul", "gris", "ambar");
    private static final List<String> RASGOS =
            List.of("neutro", "cicatriz", "pecas", "barba", "antifaz");

    private final AvatarRepositorio avatares;
    private final HistorialAvatarRepositorio historial;
    private final ClaseAvatarRepositorio clases;

    public AvatarServicio(AvatarRepositorio avatares, HistorialAvatarRepositorio historial,
                          ClaseAvatarRepositorio clases) {
        this.avatares = avatares;
        this.historial = historial;
        this.clases = clases;
    }

    public Avatar obtener(Long usuarioId) {
        return avatares.findByUsuarioId(usuarioId)
                .orElseThrow(() -> ApiException.noEncontrado("El avatar"));
    }

    /** Opciones de apariencia disponibles para la pantalla de creacion. */
    public Map<String, Object> opciones() {
        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("tonosPiel", TONOS_PIEL);
        salida.put("coloresCabello", COLORES_CABELLO);
        salida.put("coloresOjos", COLORES_OJOS);
        salida.put("rasgos", RASGOS);
        salida.put("clases", clases.findAll());
        return salida;
    }

    /**
     * Guarda la apariencia y la clase elegidas (HE-02-HU01 y HU02).
     * El avatar ya existe desde el registro, por lo que aqui se personaliza.
     */
    @Transactional
    public Avatar personalizar(Long usuarioId, String nombre, String claseCodigo, String tonoPiel,
                               String colorCabello, String colorOjos, String rasgo) {
        Avatar avatar = obtener(usuarioId);

        if (claseCodigo != null && !claseCodigo.isBlank()) {
            clases.findById(claseCodigo).orElseThrow(() -> ApiException.invalido(
                    "La clase elegida no existe en el catalogo", "claseCodigo"));
            avatar.setClaseCodigo(claseCodigo);
        }
        if (nombre != null && !nombre.isBlank()) {
            avatar.setNombre(nombre.trim());
        }
        if (tonoPiel != null) {
            avatar.setTonoPiel(validar(tonoPiel, TONOS_PIEL, "tonoPiel"));
        }
        if (colorCabello != null) {
            avatar.setColorCabello(validar(colorCabello, COLORES_CABELLO, "colorCabello"));
        }
        if (colorOjos != null) {
            avatar.setColorOjos(validar(colorOjos, COLORES_OJOS, "colorOjos"));
        }
        if (rasgo != null) {
            String[] partes = rasgo.split(":", -1);
            if (partes.length == 2) {
                String modelo = validar(partes[0], List.of("hombre", "mujer"), "rasgo");
                avatar.setRasgo(modelo + ":" + validar(partes[1], RASGOS, "rasgo"));
            } else {
                avatar.setRasgo(validar(rasgo, RASGOS, "rasgo"));
            }
        }
        return avatares.save(Objects.requireNonNull(avatar));
    }

    /** Historial cronologico de niveles alcanzados (HE-02-HU05). */
    public List<HistorialAvatar> historial(Long usuarioId) {
        Avatar avatar = obtener(usuarioId);
        return historial.findByAvatarIdOrderByFechaAsc(avatar.getId());
    }

    /** Vista del avatar lista para el frontend, con su progreso de nivel. */
    public Map<String, Object> vista(Long usuarioId) {
        Avatar avatar = obtener(usuarioId);
        ClaseAvatar clase = clases.findById(Objects.requireNonNull(avatar.getClaseCodigo())).orElse(null);

        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("id", avatar.getId());
        salida.put("nombre", avatar.getNombre());
        salida.put("claseCodigo", avatar.getClaseCodigo());
        salida.put("claseNombre", clase == null ? avatar.getClaseCodigo() : clase.getNombre());
        salida.put("claseIcono", clase == null ? "@" : clase.getIcono());
        salida.put("estiloVisual", clase == null ? "verde" : clase.getEstiloVisual());
        salida.put("nivel", avatar.getNivel());
        salida.put("experiencia", avatar.getExperiencia());
        salida.put("experienciaNivelActual", Avatar.experienciaParaNivel(avatar.getNivel()));
        salida.put("experienciaSiguienteNivel",
                Avatar.experienciaParaNivel(avatar.getNivel() + 1));
        salida.put("porcentajeNivel", avatar.porcentajeNivel());
        salida.put("experienciaRestante", avatar.experienciaRestante());
        salida.put("etapaVisual", avatar.getEtapaVisual());
        salida.put("tonoPiel", avatar.getTonoPiel());
        salida.put("colorCabello", avatar.getColorCabello());
        salida.put("colorOjos", avatar.getColorOjos());
        salida.put("rasgo", avatar.getRasgo());
        salida.put("fechaCreacion", avatar.getFechaCreacion());
        return salida;
    }

    private static String validar(String valor, List<String> permitidos, String campo) {
        String limpio = valor.trim().toLowerCase();
        if (!permitidos.contains(limpio)) {
            throw ApiException.invalido(
                    "El valor '" + valor + "' no esta entre las opciones disponibles", campo);
        }
        return limpio;
    }
}
