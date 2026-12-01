package com.roommind.recompensa;

import java.util.Objects;

import com.roommind.avatar.Avatar;
import com.roommind.avatar.AvatarRepositorio;
import com.roommind.avatar.HistorialAvatar;
import com.roommind.avatar.HistorialAvatarRepositorio;
import com.roommind.catalogo.ItemCatalogo;
import com.roommind.catalogo.ItemCatalogoRepositorio;
import com.roommind.catalogo.LogroCatalogo;
import com.roommind.catalogo.LogroCatalogoRepositorio;
import com.roommind.catalogo.NivelEvolucionRepositorio;
import com.roommind.objetivo.ObjetivoRepositorio;
import com.roommind.progreso.NotificacionServicio;
import com.roommind.shared.ApiException;
import com.roommind.shared.Enums;
import com.roommind.usuario.Usuario;
import com.roommind.usuario.UsuarioRepositorio;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Otorgamiento de recompensas: experiencia, subida de nivel, items y logros
 * (epica HE-05).
 *
 * <p>Es el unico punto por el que pasa la experiencia del jugador, de modo que
 * la subida de nivel, la evolucion visual del avatar y el desbloqueo de logros
 * ocurren siempre de forma consistente, sea la recompensa de una tarea, de una
 * mazmorra, del refugio o de un evento especial.</p>
 */
@Service
public class RecompensaServicio {

    /** Reduccion aplicada mientras pesa la penalizacion del dios de las mentiras. */
    private static final double FACTOR_PENALIZADO = 0.5;

    private final AvatarRepositorio avatares;
    private final HistorialAvatarRepositorio historial;
    private final NivelEvolucionRepositorio evoluciones;
    private final ItemInventarioRepositorio inventario;
    private final ItemCatalogoRepositorio itemsCatalogo;
    private final LogroUsuarioRepositorio logrosUsuario;
    private final LogroCatalogoRepositorio logrosCatalogo;
    private final UsuarioRepositorio usuarios;
    private final ObjetivoRepositorio objetivos;
    private final NotificacionServicio notificaciones;

    public RecompensaServicio(AvatarRepositorio avatares, HistorialAvatarRepositorio historial,
                              NivelEvolucionRepositorio evoluciones,
                              ItemInventarioRepositorio inventario,
                              ItemCatalogoRepositorio itemsCatalogo,
                              LogroUsuarioRepositorio logrosUsuario,
                              LogroCatalogoRepositorio logrosCatalogo,
                              UsuarioRepositorio usuarios, ObjetivoRepositorio objetivos,
                              NotificacionServicio notificaciones) {
        this.avatares = avatares;
        this.historial = historial;
        this.evoluciones = evoluciones;
        this.inventario = inventario;
        this.itemsCatalogo = itemsCatalogo;
        this.logrosUsuario = logrosUsuario;
        this.logrosCatalogo = logrosCatalogo;
        this.usuarios = usuarios;
        this.objetivos = objetivos;
        this.notificaciones = notificaciones;
    }

    /**
     * Resumen de lo que entrego una recompensa, para que el frontend pueda
     * mostrar la animacion que distingue experiencia de items (HE-05-HU05).
     */
    public record Entrega(int experiencia, int nivelAnterior, int nivelNuevo,
                          boolean subioNivel, boolean evoluciono, int etapaVisual,
                          List<String> itemsEntregados, List<String> logrosDesbloqueados,
                          String mensaje) {
    }

    /** Datos que necesita el combate de la mazmorra sobre los items equipados. */
    public record BonoEquipo(int bono, List<String> itemsUsados) {
    }

    // ------------------------------------------------------------------
    // HE-05-HU01 y HU02: experiencia y nivel
    // ------------------------------------------------------------------

    /**
     * Suma experiencia al avatar del usuario y resuelve todas sus consecuencias.
     *
     * @param experienciaBruta experiencia antes de aplicar la penalizacion vigente
     * @param motivo           texto que acompana la notificacion
     */
    @Transactional
    public Entrega otorgar(Long usuarioId, int experienciaBruta, List<String> itemsCodigos,
                           Enums.OrigenItem origen, String motivo) {

        Usuario usuario = usuarios.findById(Objects.requireNonNull(usuarioId))
                .orElseThrow(() -> ApiException.noEncontrado("El usuario"));
        Avatar avatar = avatares.findByUsuarioId(usuarioId)
                .orElseThrow(() -> ApiException.noEncontrado("El avatar"));

        int experiencia = experienciaBruta;
        if (usuario.isPenalizado() && experiencia > 0) {
            // El castigo narrativo es proporcional y recuperable (HE-10-HU05 CA-02).
            experiencia = (int) Math.round(experiencia * FACTOR_PENALIZADO);
        }

        int nivelAnterior = avatar.getNivel();
        avatar.sumarExperiencia(experiencia);
        int nivelNuevo = avatar.getNivel();
        boolean subioNivel = nivelNuevo > nivelAnterior;

        // HE-02-HU04: la apariencia cambia solo en los niveles configurados como hito.
        int etapaAnterior = avatar.getEtapaVisual();
        int etapaNueva = etapaVisualPara(nivelNuevo);
        boolean evoluciono = etapaNueva > etapaAnterior;
        if (evoluciono) {
            avatar.setEtapaVisual(etapaNueva);
        }
        avatares.save(avatar);

        if (subioNivel) {
            String titulo = tituloEvolucion(nivelNuevo);
            historial.save(new HistorialAvatar(avatar.getId(), nivelNuevo, etapaNueva, titulo));
            notificaciones.crear(usuario, Enums.TipoNotificacion.LOGRO,
                    "Subiste al nivel " + nivelNuevo, titulo, "^");
        }

        // HE-05-HU03: entrega de items
        List<String> entregados = new ArrayList<>();
        if (itemsCodigos != null) {
            for (String codigo : itemsCodigos) {
                if (codigo != null && !codigo.isBlank()
                        && entregarItem(usuarioId, codigo, origen, motivo)) {
                    entregados.add(codigo);
                }
            }
        }

        // HE-05-HU06: logros
        List<String> logrosNuevos = revisarLogros(usuario, avatar);

        String mensaje = construirMensaje(experiencia, entregados.size(), subioNivel);
        if (experiencia > 0) {
            notificaciones.crear(usuario, Enums.TipoNotificacion.MISION,
                    "+" + experiencia + " de experiencia", motivo, "*");
        }

        return new Entrega(experiencia, nivelAnterior, nivelNuevo, subioNivel, evoluciono,
                avatar.getEtapaVisual(), entregados, logrosNuevos, mensaje);
    }

    /** Retira experiencia con un tope, sin dejar caer al avatar del nivel 1. */
    @Transactional
    public int retirarExperiencia(Long usuarioId, int puntos) {
        Avatar avatar = avatares.findByUsuarioId(usuarioId)
                .orElseThrow(() -> ApiException.noEncontrado("El avatar"));
        int antes = avatar.getExperiencia();
        avatar.sumarExperiencia(-Math.abs(puntos));
        avatares.save(avatar);
        return antes - avatar.getExperiencia();
    }

    // ------------------------------------------------------------------
    // Items e inventario
    // ------------------------------------------------------------------

    /** Agrega un item al inventario, acumulando cantidad si ya lo tenia. */
    @Transactional
    public boolean entregarItem(Long usuarioId, String itemCodigo, Enums.OrigenItem origen,
                                String detalleOrigen) {
        Optional<ItemCatalogo> catalogo = itemsCatalogo.findById(Objects.requireNonNull(itemCodigo));
        if (catalogo.isEmpty()) {
            return false;
        }
        Optional<ItemInventario> existente =
                inventario.findByUsuarioIdAndItemCodigo(usuarioId, itemCodigo);
        if (existente.isPresent()) {
            ItemInventario item = existente.get();
            item.setCantidad(item.getCantidad() + 1);
            inventario.save(item);
        } else {
            inventario.save(new ItemInventario(usuarioId, itemCodigo, origen, detalleOrigen));
        }
        usuarios.findById(Objects.requireNonNull(usuarioId)).ifPresent(usuario ->
                notificaciones.crear(usuario, Enums.TipoNotificacion.LOGRO,
                        "Obtuviste " + catalogo.get().getNombre(),
                        catalogo.get().getDescripcion(), catalogo.get().getIcono()));
        return true;
    }

    /** Quita una unidad de un item del inventario; util al revertir recompensas. */
    @Transactional
    public void quitarItem(Long usuarioId, String itemCodigo) {
        inventario.findByUsuarioIdAndItemCodigo(usuarioId, itemCodigo).ifPresent(item -> {
            if (item.getCantidad() <= 1) {
                inventario.delete(item);
            } else {
                item.setCantidad(item.getCantidad() - 1);
                inventario.save(item);
            }
        });
    }

    @Transactional
    public ItemInventario alternarEquipado(Long usuarioId, Long itemId) {
        ItemInventario item = inventario.findByIdAndUsuarioId(itemId, usuarioId)
                .orElseThrow(() -> ApiException.noEncontrado("El item"));
        item.setEquipado(!item.isEquipado());
        return inventario.save(item);
    }

    /** Suma el bono de mazmorra de todos los items equipados. */
    public BonoEquipo bonoDeEquipo(Long usuarioId) {
        int total = 0;
        List<String> usados = new ArrayList<>();
        for (ItemInventario item : inventario.findByUsuarioIdAndEquipadoTrue(usuarioId)) {
            Optional<ItemCatalogo> catalogo = itemsCatalogo.findById(Objects.requireNonNull(item.getItemCodigo()));
            if (catalogo.isPresent()) {
                total += catalogo.get().getBonoMazmorra();
                usados.add(catalogo.get().getNombre());
            }
        }
        return new BonoEquipo(total, usados);
    }

    /** Elige el item de recompensa que corresponde a una dificultad dada. */
    public String itemParaDificultad(int ordenDificultad) {
        List<ItemCatalogo> candidatos = itemsCatalogo.findAll().stream()
                .filter(i -> i.getTipo() != Enums.TipoItem.TROFEO)
                .sorted(Comparator.comparingInt(valor -> valor.getBonoMazmorra()))
                .toList();
        if (candidatos.isEmpty()) {
            return null;
        }
        int indice = Math.min(candidatos.size() - 1, Math.max(0, ordenDificultad - 1));
        return candidatos.get(indice).getCodigo();
    }

    // ------------------------------------------------------------------
    // HE-05-HU06: logros
    // ------------------------------------------------------------------

    /** Revisa todas las condiciones de logro y desbloquea las que se cumplan. */
    @Transactional
    public List<String> revisarLogros(Usuario usuario, Avatar avatar) {
        List<String> nuevos = new ArrayList<>();
        long objetivosSuperados = objetivos.countByUsuarioIdAndEstadoAndEliminadoFalse(
                usuario.getId(), Enums.EstadoObjetivo.SUPERADO);

        for (LogroCatalogo logro : logrosCatalogo.findAll()) {
            if (logrosUsuario.existsByUsuarioIdAndLogroCodigo(usuario.getId(), logro.getCodigo())) {
                continue;
            }
            boolean cumple = switch (logro.getCondicion()) {
                case NIVEL_ALCANZADO -> avatar.getNivel() >= logro.getValorRequerido();
                case OBJETIVOS_SUPERADOS -> objetivosSuperados >= logro.getValorRequerido();
                case MAZMORRAS_GANADAS -> objetivosSuperados >= logro.getValorRequerido();
                case TAREAS_CUMPLIDAS, RACHA_TAREAS -> false; // se evaluan con el contador externo
            };
            if (cumple) {
                logrosUsuario.save(new LogroUsuario(usuario.getId(), logro.getCodigo()));
                nuevos.add(logro.getCodigo());
                notificaciones.crear(usuario, Enums.TipoNotificacion.LOGRO,
                        "Logro desbloqueado: " + logro.getNombre(),
                        logro.getDescripcion(), logro.getIcono());
            }
        }
        return nuevos;
    }

    /**
     * Revisa los logros que dependen de contadores de tareas, que el modulo de
     * objetivos conoce mejor que este servicio.
     */
    @Transactional
    public List<String> revisarLogrosDeTareas(Long usuarioId, long tareasCumplidas, int racha) {
        List<String> nuevos = new ArrayList<>();
        Usuario usuario = usuarios.findById(Objects.requireNonNull(usuarioId)).orElse(null);
        if (usuario == null) {
            return nuevos;
        }
        for (LogroCatalogo logro : logrosCatalogo.findAll()) {
            if (logrosUsuario.existsByUsuarioIdAndLogroCodigo(usuarioId, logro.getCodigo())) {
                continue;
            }
            boolean cumple = switch (logro.getCondicion()) {
                case TAREAS_CUMPLIDAS -> tareasCumplidas >= logro.getValorRequerido();
                case RACHA_TAREAS -> racha >= logro.getValorRequerido();
                default -> false;
            };
            if (cumple) {
                logrosUsuario.save(new LogroUsuario(usuarioId, logro.getCodigo()));
                nuevos.add(logro.getCodigo());
                notificaciones.crear(usuario, Enums.TipoNotificacion.LOGRO,
                        "Logro desbloqueado: " + logro.getNombre(),
                        logro.getDescripcion(), logro.getIcono());
            }
        }
        return nuevos;
    }

    // ------------------------------------------------------------------
    // Apoyo
    // ------------------------------------------------------------------

    /** Etapa visual que corresponde a un nivel, segun la tabla de evolucion. */
    public int etapaVisualPara(int nivel) {
        return evoluciones.findAllByOrderByNivelAsc().stream()
                .filter(e -> e.getNivel() <= nivel)
                .map(valor -> valor.getEtapaVisual())
                .reduce((primero, segundo) -> segundo)
                .orElse(1);
    }

    private String tituloEvolucion(int nivel) {
        return evoluciones.findAllByOrderByNivelAsc().stream()
                .filter(e -> e.getNivel() <= nivel)
                .reduce((primero, segundo) -> segundo)
                .map(valor -> valor.getTitulo())
                .orElse("Nivel " + nivel);
    }

    private String construirMensaje(int experiencia, int items, boolean subioNivel) {
        StringBuilder sb = new StringBuilder();
        if (experiencia > 0) {
            sb.append("Ganaste ").append(experiencia).append(" de experiencia");
        }
        if (items > 0) {
            sb.append(sb.isEmpty() ? "Obtuviste " : " y obtuviste ")
                    .append(items).append(items == 1 ? " item" : " items");
        }
        if (subioNivel) {
            sb.append(sb.isEmpty() ? "Subiste de nivel" : ". Subiste de nivel");
        }
        return sb.isEmpty() ? "Registro guardado" : sb.append(".").toString();
    }
}
