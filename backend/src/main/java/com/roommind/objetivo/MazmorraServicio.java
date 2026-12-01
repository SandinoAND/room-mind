package com.roommind.objetivo;

import java.util.Objects;

import com.roommind.avatar.Avatar;
import com.roommind.avatar.AvatarRepositorio;
import com.roommind.catalogo.ClaseAvatarRepositorio;
import com.roommind.catalogo.NivelDificultad;
import com.roommind.catalogo.NivelDificultadRepositorio;
import com.roommind.narrativa.NarrativaServicio;
import com.roommind.progreso.NotificacionServicio;
import com.roommind.recompensa.RecompensaServicio;
import com.roommind.shared.ApiException;
import com.roommind.shared.Enums;
import com.roommind.usuario.Usuario;
import com.roommind.usuario.UsuarioRepositorio;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ciclo de la mazmorra: apertura al vencer el plazo, resolucion por etapas,
 * penalizacion acotada y reintento (HE-08-HU04 a HU07).
 *
 * <p>No hay combate por turnos manual. El desenlace se calcula en el backend a
 * partir del nivel de preparacion, el nivel del avatar, la clase elegida y los
 * items equipados, y siempre se le explica al jugador que factores influyeron.</p>
 */
@Service
public class MazmorraServicio {

    /** Numero de etapas en que se divide el enfrentamiento. */
    private static final int ETAPAS = 5;

    /** Tope de experiencia que se puede perder en una derrota (HE-08-HU06). */
    private static final int TOPE_PENALIZACION = 80;

    private final ObjetivoRepositorio objetivos;
    private final TareaRepositorio tareas;
    private final IntentoMazmorraRepositorio intentos;
    private final AvatarRepositorio avatares;
    private final ClaseAvatarRepositorio clases;
    private final NivelDificultadRepositorio dificultades;
    private final UsuarioRepositorio usuarios;
    private final RecompensaServicio recompensas;
    private final NarrativaServicio narrativa;
    private final NotificacionServicio notificaciones;
    private final ObjetivoServicio objetivoServicio;

    public MazmorraServicio(ObjetivoRepositorio objetivos, TareaRepositorio tareas,
                            IntentoMazmorraRepositorio intentos, AvatarRepositorio avatares,
                            ClaseAvatarRepositorio clases,
                            NivelDificultadRepositorio dificultades,
                            UsuarioRepositorio usuarios, RecompensaServicio recompensas,
                            NarrativaServicio narrativa, NotificacionServicio notificaciones,
                            ObjetivoServicio objetivoServicio) {
        this.objetivos = objetivos;
        this.tareas = tareas;
        this.intentos = intentos;
        this.avatares = avatares;
        this.clases = clases;
        this.dificultades = dificultades;
        this.usuarios = usuarios;
        this.recompensas = recompensas;
        this.narrativa = narrativa;
        this.notificaciones = notificaciones;
        this.objetivoServicio = objetivoServicio;
    }

    // ------------------------------------------------------------------
    // HE-08-HU04: entrada a la mazmorra
    // ------------------------------------------------------------------

    /**
     * Estado de la puerta de la mazmorra: si esta habilitada y, si no, cuantos
     * dias faltan para la fecha limite.
     */
    public Map<String, Object> estadoPuerta(Long usuarioId, Long objetivoId) {
        Objetivo objetivo = objetivoServicio.obtener(usuarioId, objetivoId);
        long dias = objetivo.diasRestantes(LocalDate.now());

        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("objetivoId", objetivoId);
        salida.put("estado", objetivo.getEstado());
        salida.put("enemigoNombre", objetivo.getEnemigoNombre());
        salida.put("enemigoBiografia", objetivo.getEnemigoBiografia());
        salida.put("ambiente", objetivo.getAmbienteMazmorra());
        salida.put("nivelPreparacion", (int) Math.round(objetivo.getNivelPreparacion()));
        salida.put("diasRestantes", dias);

        boolean habilitada = objetivo.getEstado() == Enums.EstadoObjetivo.MAZMORRA_DISPONIBLE;
        salida.put("habilitada", habilitada);
        if (habilitada) {
            salida.put("mensaje", "La puerta esta abierta. " + objetivo.getEnemigoNombre()
                    + " te espera al fondo de " + objetivo.getAmbienteMazmorra() + ".");
        } else if (objetivo.getEstado() == Enums.EstadoObjetivo.PREPARACION) {
            // CA-02: acceso bloqueado antes del plazo, informando cuanto falta.
            salida.put("mensaje", "Todavia estas en fase de preparacion. Faltan " + dias
                    + (dias == 1 ? " dia" : " dias") + " para la fecha limite.");
        } else {
            salida.put("mensaje", "Esta mazmorra ya fue resuelta.");
        }
        return salida;
    }

    /**
     * Abre la mazmorra de los objetivos cuyo plazo vencio, congelando los
     * parametros del enfrentamiento en ese momento.
     */
    @Transactional
    public int abrirMazmorrasVencidas() {
        List<Objetivo> vencidos = objetivos
                .findByEstadoAndFechaLimiteLessThanAndEliminadoFalse(
                        Enums.EstadoObjetivo.PREPARACION, LocalDate.now());
        for (Objetivo objetivo : vencidos) {
            objetivo.setEstado(Enums.EstadoObjetivo.MAZMORRA_DISPONIBLE);
            objetivos.save(objetivo);
            usuarios.findById(Objects.requireNonNull(objetivo.getUsuarioId())).ifPresent(usuario ->
                    notificaciones.crear(usuario, Enums.TipoNotificacion.MISION,
                            "La mazmorra de " + objetivo.getTitulo() + " esta abierta",
                            "Llego la fecha limite. " + objetivo.getEnemigoNombre()
                                    + " te espera: el desafio final esta disponible.", "X"));
        }
        return vencidos.size();
    }

    // ------------------------------------------------------------------
    // HE-08-HU05: resolucion del enfrentamiento
    // ------------------------------------------------------------------

    /** Resultado completo de un enfrentamiento, listo para animar en el frontend. */
    public record Resultado(Enums.ResultadoIntento resultado, List<Map<String, Object>> etapas,
                            int etapasSuperadas, int etapasTotales, int poderJugador,
                            int poderEnemigo, String explicacion, String narracion,
                            RecompensaServicio.Entrega entrega, int experienciaPerdida,
                            String fragmentoDesbloqueado, boolean puedeReintentar) {
    }

    @Transactional
    public Resultado enfrentar(Long usuarioId, Long objetivoId) {
        Objetivo objetivo = objetivoServicio.obtener(usuarioId, objetivoId);
        if (objetivo.getEstado() != Enums.EstadoObjetivo.MAZMORRA_DISPONIBLE) {
            long dias = objetivo.diasRestantes(LocalDate.now());
            if (objetivo.getEstado() == Enums.EstadoObjetivo.PREPARACION) {
                throw ApiException.conflicto("Todavia no puedes entrar: faltan " + dias
                        + (dias == 1 ? " dia" : " dias") + " para la fecha limite.", "estado");
            }
            throw ApiException.conflicto("Esta mazmorra ya fue resuelta", "estado");
        }

        Usuario usuario = usuarios.findById(Objects.requireNonNull(usuarioId))
                .orElseThrow(() -> ApiException.noEncontrado("El usuario"));
        Avatar avatar = avatares.findByUsuarioId(usuarioId)
                .orElseThrow(() -> ApiException.noEncontrado("El avatar"));

        // --- Parametros congelados del enfrentamiento ---
        int preparacion = (int) Math.round(objetivo.getNivelPreparacion());
        int bonoClase = clases.findById(Objects.requireNonNull(avatar.getClaseCodigo()))
                .map(valor -> valor.getBonoPreparacion()).orElse(0);
        RecompensaServicio.BonoEquipo equipo = recompensas.bonoDeEquipo(usuarioId);
        NivelDificultad dificultad = dificultades.findById(Objects.requireNonNull(objetivo.getDificultadCodigo()))
                .orElse(null);
        int ordenDificultad = dificultad == null ? 3 : dificultad.getOrden();

        int poderJugador = preparacion + bonoClase + equipo.bono() + avatar.getNivel() * 3;
        int poderEnemigo = 45 + ordenDificultad * 14;

        // --- Resolucion por etapas ---
        List<Map<String, Object>> etapas = new ArrayList<>();
        int superadas = 0;
        for (int i = 1; i <= ETAPAS; i++) {
            // Cada etapa exige una fraccion creciente del poder del enemigo.
            int exigencia = (int) Math.round(poderEnemigo * (0.45 + 0.16 * (i - 1)));
            boolean superada = poderJugador >= exigencia;
            if (superada) {
                superadas++;
            }
            Map<String, Object> etapa = new LinkedHashMap<>();
            etapa.put("numero", i);
            etapa.put("nombre", nombreEtapa(i, objetivo.getAmbienteMazmorra()));
            etapa.put("exigencia", exigencia);
            etapa.put("poderJugador", poderJugador);
            etapa.put("superada", superada);
            etapa.put("narracion", narracionEtapa(i, superada, objetivo.getEnemigoNombre()));
            etapas.add(etapa);
            if (!superada) {
                break;
            }
        }

        boolean victoria = superadas == ETAPAS;
        String explicacion = "Preparacion " + preparacion + "/100, nivel del avatar "
                + avatar.getNivel() + " (+" + (avatar.getNivel() * 3) + "), bono de clase +"
                + bonoClase + ", items equipados +" + equipo.bono()
                + ". Poder total " + poderJugador + " frente a un enemigo de dificultad "
                + (dificultad == null ? "Normal" : dificultad.getNombre())
                + " con poder " + poderEnemigo + ".";

        IntentoMazmorra intento = new IntentoMazmorra(objetivoId, objetivo.getIntentos() + 1,
                victoria ? Enums.ResultadoIntento.VICTORIA : Enums.ResultadoIntento.DERROTA,
                objetivo.getNivelPreparacion(), avatar.getNivel(), equipo.bono(),
                ETAPAS, superadas, serializarEtapas(etapas), explicacion);

        objetivo.setIntentos(objetivo.getIntentos() + 1);

        RecompensaServicio.Entrega entrega;
        int perdida = 0;
        String fragmento = null;
        String narracion;

        if (victoria) {
            objetivo.setEstado(Enums.EstadoObjetivo.SUPERADO);

            // Recompensas finales proporcionales a la dificultad (HE-05).
            int experiencia = (int) Math.round(
                    120 * (dificultad == null ? 1.3 : dificultad.getMultiplicadorExperiencia()));
            List<String> items = new ArrayList<>();
            String trofeo = ordenDificultad >= 5 ? "CORONA_CUMBRE"
                    : recompensas.itemParaDificultad(ordenDificultad + 1);
            if (trofeo != null) {
                items.add(trofeo);
            }
            entrega = recompensas.otorgar(usuarioId, experiencia, items,
                    Enums.OrigenItem.MAZMORRA, "Victoria sobre " + objetivo.getEnemigoNombre());

            // La victoria revela un fragmento de la historia (HE-04-HU01).
            fragmento = narrativa.desbloquearSiguiente(usuarioId, objetivoId);
            intento.setExperienciaOtorgada(entrega.experiencia());
            intento.setFragmentoDesbloqueado(fragmento);
            intento.setItemObtenido(items.isEmpty() ? null : items.get(0));

            narracion = objetivo.getEnemigoNombre() + " se deshace en ceniza y el aire de "
                    + objetivo.getAmbienteMazmorra() + " se queda quieto. Lo que viniste a "
                    + "hacer, lo hiciste.";
            notificaciones.crear(usuario, Enums.TipoNotificacion.MISION,
                    "Venciste a " + objetivo.getEnemigoNombre(),
                    "Superaste " + objetivo.getTitulo() + ". La montana te cede un nivel.", "V");
        } else {
            objetivo.setEstado(Enums.EstadoObjetivo.FALLIDO);

            // HE-08-HU06: penalizacion acotada, sin borrar el progreso real.
            int castigo = Math.min(TOPE_PENALIZACION, 20 + ordenDificultad * 8);
            int reduccionGuardian = clases.findById(Objects.requireNonNull(avatar.getClaseCodigo()))
                    .map(c -> "GUARDIAN".equals(c.getCodigo()) ? castigo / 3 : 0).orElse(0);
            perdida = recompensas.retirarExperiencia(usuarioId, castigo - reduccionGuardian);
            intento.setExperienciaPerdida(perdida);

            entrega = new RecompensaServicio.Entrega(0, avatar.getNivel(), avatar.getNivel(),
                    false, false, avatar.getEtapaVisual(), List.of(), List.of(),
                    "No hubo recompensa en este intento.");

            narracion = "Caes en la etapa " + (superadas + 1) + ". "
                    + objetivo.getEnemigoNombre() + " no celebra: solo vuelve a su sitio, "
                    + "como si siempre hubiera sabido que ibas a volver. "
                    + "Las tareas que si cumpliste siguen contando. Define un plazo nuevo "
                    + "y sube otra vez.";
            notificaciones.crear(usuario, Enums.TipoNotificacion.MISION,
                    "Caiste en " + objetivo.getTitulo(),
                    "Perdiste " + perdida + " de experiencia, pero tu progreso real se "
                            + "conserva. Puedes reintentar con un plazo nuevo.", "x");
        }

        objetivos.save(objetivo);
        intentos.save(intento);

        return new Resultado(intento.getResultado(), etapas, superadas, ETAPAS, poderJugador,
                poderEnemigo, explicacion, narracion, entrega, perdida, fragmento, !victoria);
    }

    // ------------------------------------------------------------------
    // HE-08-HU07: reintento
    // ------------------------------------------------------------------

    /**
     * Reinicia la fase de preparacion con una fecha limite nueva, conservando el
     * historial de intentos y las tareas ya cumplidas.
     */
    @Transactional
    public Map<String, Object> reintentar(Long usuarioId, Long objetivoId,
                                          LocalDate nuevaFechaLimite) {
        Objetivo objetivo = objetivoServicio.obtener(usuarioId, objetivoId);
        if (objetivo.getEstado() != Enums.EstadoObjetivo.FALLIDO) {
            throw ApiException.conflicto(
                    "Solo se puede reintentar un objetivo que se haya fallado", "estado");
        }
        if (nuevaFechaLimite == null || !nuevaFechaLimite.isAfter(LocalDate.now())) {
            throw ApiException.invalido(
                    "La nueva fecha limite debe ser posterior a hoy", "fechaLimite");
        }

        objetivo.setFechaLimite(nuevaFechaLimite);
        objetivo.setEstado(Enums.EstadoObjetivo.PREPARACION);

        // Las tareas incumplidas vuelven a estar pendientes en periodos nuevos;
        // las cumplidas se conservan intactas.
        List<Tarea> todas = tareas.findByObjetivoIdOrderBySecuenciaAsc(objetivoId);
        List<Tarea> aRegenerar = todas.stream()
                .filter(t -> t.getEstado() == Enums.EstadoTarea.INCUMPLIDA).toList();

        LocalDate cursor = LocalDate.now();
        int secuencia = todas.size() + 1;
        List<Tarea> nuevas = new ArrayList<>();
        for (Tarea anterior : aRegenerar) {
            if (cursor.isAfter(nuevaFechaLimite)) {
                break;
            }
            LocalDate fin = cursor.plusDays(anterior.getPeriodicidad().getDias() - 1L);
            if (fin.isAfter(nuevaFechaLimite)) {
                fin = nuevaFechaLimite;
            }
            nuevas.add(new Tarea(objetivoId, anterior.getTitulo(), anterior.getPeriodicidad(),
                    new Tarea.Periodo(cursor, fin), anterior.getExperienciaBase(), anterior.isRequiereEvidencia(),
                    secuencia++));
            cursor = fin.plusDays(1);
        }
        tareas.saveAll(nuevas);

        long total = Math.max(1, tareas.countByObjetivoId(objetivoId));
        long cumplidas = tareas.countByObjetivoIdAndEstado(objetivoId,
                Enums.EstadoTarea.CUMPLIDA);
        objetivo.setNivelPreparacion(Math.min(100.0, cumplidas * 100.0 / total));
        objetivos.save(objetivo);

        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("objetivoId", objetivoId);
        salida.put("estado", objetivo.getEstado());
        salida.put("fechaLimite", nuevaFechaLimite);
        salida.put("intentosAnteriores", objetivo.getIntentos());
        salida.put("tareasRegeneradas", nuevas.size());
        salida.put("nivelPreparacion", (int) Math.round(objetivo.getNivelPreparacion()));
        salida.put("mensaje", "Nuevo ciclo de preparacion abierto. Se conservo el registro "
                + "de tus " + objetivo.getIntentos() + " intento(s) anterior(es) y las tareas "
                + "que ya habias cumplido.");
        return salida;
    }

    public List<IntentoMazmorra> historial(Long usuarioId, Long objetivoId) {
        objetivoServicio.obtener(usuarioId, objetivoId);
        return intentos.findByObjetivoIdOrderByNumeroAsc(objetivoId);
    }

    // ------------------------------------------------------------------
    // Narracion de las etapas
    // ------------------------------------------------------------------

    private static String nombreEtapa(int numero, String ambiente) {
        return switch (numero) {
            case 1 -> "La entrada de " + ambiente;
            case 2 -> "El pasillo de las excusas";
            case 3 -> "La sala de lo que dejaste a medias";
            case 4 -> "El umbral del enemigo";
            default -> "El enfrentamiento final";
        };
    }

    private static String narracionEtapa(int numero, boolean superada, String enemigo) {
        if (!superada) {
            return switch (numero) {
                case 1 -> "No pasas de la entrada. El suelo no te reconoce el paso.";
                case 2 -> "Las excusas tienen tu voz y esta vez te convencen.";
                case 3 -> "Lo que dejaste a medias te sujeta por los tobillos.";
                case 4 -> "Llegas al umbral sin aire. " + enemigo + " ni se levanta.";
                default -> enemigo + " te derriba en el ultimo tramo.";
            };
        }
        return switch (numero) {
            case 1 -> "Entras firme. Las paredes se apartan lo justo.";
            case 2 -> "Reconoces cada excusa y sigues caminando.";
            case 3 -> "Lo inacabado te mira pasar sin poder detenerte.";
            case 4 -> "Cruzas el umbral. " + enemigo + " por fin se pone de pie.";
            default -> "Tu ultimo golpe cae donde tenia que caer.";
        };
    }

    /** Serializa las etapas a una cadena compacta para guardarla en el intento. */
    private static String serializarEtapas(List<Map<String, Object>> etapas) {
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> etapa : etapas) {
            if (!sb.isEmpty()) {
                sb.append(" | ");
            }
            sb.append(etapa.get("numero")).append(". ").append(etapa.get("nombre"))
                    .append(" -> ").append(Boolean.TRUE.equals(etapa.get("superada"))
                            ? "superada" : "fallida");
        }
        String texto = sb.toString();
        return texto.length() > 1990 ? texto.substring(0, 1990) : texto;
    }
}
