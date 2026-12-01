package com.roommind.config;

import java.util.Objects;

import com.roommind.catalogo.Caido;
import com.roommind.catalogo.CaidoRepositorio;
import com.roommind.catalogo.CategoriaObjetivo;
import com.roommind.catalogo.CategoriaObjetivoRepositorio;
import com.roommind.catalogo.ClaseAvatar;
import com.roommind.catalogo.ClaseAvatarRepositorio;
import com.roommind.catalogo.DialogoRefugio;
import com.roommind.catalogo.DialogoRefugioRepositorio;
import com.roommind.catalogo.EventoCatalogo;
import com.roommind.catalogo.EventoCatalogoRepositorio;
import com.roommind.catalogo.FragmentoLore;
import com.roommind.catalogo.FragmentoLoreRepositorio;
import com.roommind.catalogo.ItemCatalogo;
import com.roommind.catalogo.ItemCatalogoRepositorio;
import com.roommind.catalogo.LogroCatalogo;
import com.roommind.catalogo.LogroCatalogoRepositorio;
import com.roommind.catalogo.NivelDificultad;
import com.roommind.catalogo.NivelDificultadRepositorio;
import com.roommind.catalogo.NivelEvolucion;
import com.roommind.catalogo.NivelEvolucionRepositorio;
import com.roommind.catalogo.PersonajeRefugio;
import com.roommind.catalogo.PersonajeRefugioRepositorio;
import com.roommind.catalogo.PlantillaTarea;
import com.roommind.catalogo.PlantillaTareaRepositorio;
import com.roommind.shared.Enums;
import java.util.List;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;

/**
 * Carga los catalogos parametrizables de Room Mind la primera vez que arranca
 * la aplicacion. Es idempotente: si la tabla ya tiene filas, no hace nada.
 *
 * <p>Aqui vive el contenido que da personalidad al mundo: el mar de las
 * cenizas, la montana sagrada, los dioses y los personajes del refugio.</p>
 */
@Component
public class DatosIniciales implements ApplicationRunner {

    private final ClaseAvatarRepositorio clases;
    private final NivelDificultadRepositorio dificultades;
    private final CategoriaObjetivoRepositorio categorias;
    private final ItemCatalogoRepositorio items;
    private final LogroCatalogoRepositorio logros;
    private final FragmentoLoreRepositorio lore;
    private final PersonajeRefugioRepositorio personajes;
    private final DialogoRefugioRepositorio dialogos;
    private final CaidoRepositorio caidos;
    private final EventoCatalogoRepositorio eventos;
    private final PlantillaTareaRepositorio plantillas;
    private final NivelEvolucionRepositorio evoluciones;

    public DatosIniciales(ClaseAvatarRepositorio clases, NivelDificultadRepositorio dificultades,
                          CategoriaObjetivoRepositorio categorias, ItemCatalogoRepositorio items,
                          LogroCatalogoRepositorio logros, FragmentoLoreRepositorio lore,
                          PersonajeRefugioRepositorio personajes, DialogoRefugioRepositorio dialogos,
                          CaidoRepositorio caidos, EventoCatalogoRepositorio eventos,
                          PlantillaTareaRepositorio plantillas,
                          NivelEvolucionRepositorio evoluciones) {
        this.clases = clases;
        this.dificultades = dificultades;
        this.categorias = categorias;
        this.items = items;
        this.logros = logros;
        this.lore = lore;
        this.personajes = personajes;
        this.dialogos = dialogos;
        this.caidos = caidos;
        this.eventos = eventos;
        this.plantillas = plantillas;
        this.evoluciones = evoluciones;
    }

    @Override
    public void run(ApplicationArguments args) {
        cargarClases();
        cargarDificultades();
        cargarCategorias();
        cargarItems();
        cargarLogros();
        cargarLore();
        cargarRefugio();
        cargarCaidos();
        cargarEventos();
        cargarPlantillasTarea();
        cargarEvoluciones();
    }

    // ------------------------------------------------------------------
    // HE-02: clases de avatar y evolucion visual
    // ------------------------------------------------------------------

    private void cargarClases() {
        if (clases.count() > 0) {
            return;
        }
        clases.saveAll(Objects.requireNonNull(List.of(
                new ClaseAvatar("GUERRERO", "Guerrero",
                        "Resiste donde otros abandonan. Gana ventaja cuando el plazo aprieta "
                                + "y las tareas se acumulan.", 10, "rojo", "@"),
                new ClaseAvatar("MAGO", "Mago",
                        "Convierte el conocimiento en poder. Obtiene mas experiencia de las "
                                + "tareas de estudio y de idiomas.", 8, "violeta", "%"),
                new ClaseAvatar("EXPLORADOR", "Explorador",
                        "Avanza poco a poco, pero nunca se detiene. Premia la constancia "
                                + "diaria por encima del esfuerzo repentino.", 12, "verde", "&"),
                new ClaseAvatar("ARTESANO", "Artesano",
                        "Construye con las manos lo que imagina. Favorece los proyectos "
                                + "personales de largo aliento.", 9, "ambar", "#"),
                new ClaseAvatar("GUARDIAN", "Guardian",
                        "Protege lo que ya ha ganado. Reduce la penalizacion sufrida al ser "
                                + "derrotado en la mazmorra.", 7, "azul", "+")
        )));
    }

    private void cargarEvoluciones() {
        if (evoluciones.count() > 0) {
            return;
        }
        evoluciones.saveAll(Objects.requireNonNull(List.of(
                new NivelEvolucion(1, 1, "Nacido de las cenizas",
                        "Acabas de llegar a la orilla. Nadie conoce tu nombre todavia."),
                new NivelEvolucion(3, 2, "Caminante",
                        "Tu silueta se afirma. La ropa raida deja ver las primeras marcas."),
                new NivelEvolucion(6, 3, "Escalador",
                        "Las manos se te han endurecido. La montana empieza a reconocerte."),
                new NivelEvolucion(10, 4, "Portador de nombre",
                        "Tu figura cambia: el equipo ya no es prestado, es tuyo."),
                new NivelEvolucion(15, 5, "Rival de los dioses",
                        "Hay un brillo en ti que incomoda a los que habitan la cumbre.")
        )));
    }

    // ------------------------------------------------------------------
    // HE-03: niveles de dificultad
    // ------------------------------------------------------------------

    private void cargarDificultades() {
        if (dificultades.count() > 0) {
            return;
        }
        dificultades.saveAll(Objects.requireNonNull(List.of(
                new NivelDificultad("CACHORRITO", "Cachorrito", 0.8, 1, "o", "#7ee787"),
                new NivelDificultad("FACIL", "Facil", 1.0, 2, "o", "#9be9a8"),
                new NivelDificultad("NORMAL", "Normal", 1.3, 3, "x", "#e3b341"),
                new NivelDificultad("DIFICIL", "Dificil", 1.7, 4, "x", "#f0883e"),
                new NivelDificultad("SANGRE", "Vas a llorar sangre", 2.2, 5, "X", "#f85149")
        )));
    }

    // ------------------------------------------------------------------
    // HE-11: categorias de objetivo con sus plantillas de enemigo
    // ------------------------------------------------------------------

    private void cargarCategorias() {
        if (categorias.count() > 0) {
            return;
        }
        categorias.saveAll(Objects.requireNonNull(List.of(
                new CategoriaObjetivo("ESTUDIOS", "Estudios",
                        "Carreras, cursos, certificaciones y todo lo que exige sentarse a aprender.",
                        62, "La Biblioteca Sumergida",
                        "El Guardian de {objetivo}",
                        "Nacio de todas las paginas que alguien juro leer y nunca abrio. "
                                + "Habita la Biblioteca Sumergida, donde el agua borra los "
                                + "apuntes de los que llegaron sin preparacion. No ataca: "
                                + "espera, y el tiempo hace el resto.",
                        "L", "#58a6ff", 36, false),
                new CategoriaObjetivo("ECONOMICAS", "Metas economicas",
                        "Ahorro, deudas, ingresos y orden en las finanzas personales.",
                        70, "La Boveda de Ceniza",
                        "El Acreedor de {objetivo}",
                        "Lleva un libro donde anota cada promesa que te hiciste y rompiste. "
                                + "Su cuerpo esta hecho de monedas que nunca llegaron a su "
                                + "destino. Cobra siempre, aunque no siempre en dinero.",
                        "$", "#e3b341", 48, true),
                new CategoriaObjetivo("IDIOMAS", "Idiomas",
                        "Aprender o sostener una lengua distinta a la propia.",
                        55, "La Torre de las Lenguas Rotas",
                        "El Mudo de {objetivo}",
                        "Un dia tuvo mil palabras y las perdio todas por no usarlas. "
                                + "Ahora arrebata las palabras de quien llega a su torre sin "
                                + "haberlas practicado. Solo retrocede ante quien le habla "
                                + "todos los dias.",
                        "A", "#bc8cff", 36, false),
                new CategoriaObjetivo("BLANDAS", "Habilidades blandas",
                        "Habitos, disciplina, comunicacion, cuerpo y mente.",
                        50, "El Espejo del Mar",
                        "La Sombra de {objetivo}",
                        "Tiene tu cara, tu voz y tus excusas. Es el unico enemigo del mundo "
                                + "que conoce de antemano todos tus argumentos para no "
                                + "empezar hoy. Se debilita cada vez que haces lo que dijiste "
                                + "que harias.",
                        "S", "#7ee787", 24, false),
                new CategoriaObjetivo("PROYECTOS", "Proyectos personales",
                        "Construir algo propio: una app, un libro, un negocio, una obra.",
                        66, "El Taller Derrumbado",
                        "El Inacabado de {objetivo}",
                        "Es la suma de todos los proyectos que alguien empezo con entusiasmo "
                                + "y dejo a medias. Cada pieza suelta de su cuerpo fue la "
                                + "buena idea de alguien. Teme profundamente a quien termina "
                                + "lo que empieza.",
                        "P", "#f0883e", 48, true)
        )));
    }

    // ------------------------------------------------------------------
    // HE-05 y HE-09: items
    // ------------------------------------------------------------------

    private void cargarItems() {
        if (items.count() > 0) {
            return;
        }
        items.saveAll(Objects.requireNonNull(List.of(
                new ItemCatalogo("ANTORCHA_CENIZA", "Antorcha de ceniza",
                        "Arde con lo que ya se quemo. Ilumina una etapa mas de la mazmorra.",
                        Enums.TipoItem.APOYO, Enums.Rareza.COMUN, "i", 5, "CACHORRITO"),
                new ItemCatalogo("CUERDA_HABITO", "Cuerda del habito",
                        "Trenzada con dias repetidos. Sostiene al que resbala en la subida.",
                        Enums.TipoItem.APOYO, Enums.Rareza.COMUN, "n", 6, "FACIL"),
                new ItemCatalogo("TINTA_PERSISTENTE", "Tinta persistente",
                        "No se borra ni con el agua de la Biblioteca Sumergida.",
                        Enums.TipoItem.APOYO, Enums.Rareza.RARO, "t", 9, "NORMAL"),
                new ItemCatalogo("MONEDA_HONESTA", "Moneda honesta",
                        "La unica que el Acreedor acepta sin discutir.",
                        Enums.TipoItem.APOYO, Enums.Rareza.RARO, "o", 10, "NORMAL"),
                new ItemCatalogo("ESPEJO_LIMPIO", "Espejo limpio",
                        "Te muestra como eres hoy, no como prometiste ser.",
                        Enums.TipoItem.APOYO, Enums.Rareza.EPICO, "0", 14, "DIFICIL"),
                new ItemCatalogo("MARTILLO_TERMINAR", "Martillo de terminar",
                        "Pesa mas al principio de la obra que al final.",
                        Enums.TipoItem.APOYO, Enums.Rareza.EPICO, "T", 15, "DIFICIL"),
                new ItemCatalogo("CORONA_CUMBRE", "Corona de la cumbre",
                        "Solo cae de los enemigos que hacen llorar sangre.",
                        Enums.TipoItem.TROFEO, Enums.Rareza.LEGENDARIO, "W", 20, "SANGRE"),
                new ItemCatalogo("PAN_REFUGIO", "Pan del refugio",
                        "Sabe a que alguien te esperaba. Devuelve el animo perdido.",
                        Enums.TipoItem.CONSUMIBLE, Enums.Rareza.COMUN, "=", 4, null),
                new ItemCatalogo("MAPA_RAIDO", "Mapa raido",
                        "Marca los lugares donde otros se rindieron, para que tu no.",
                        Enums.TipoItem.APOYO, Enums.Rareza.RARO, "m", 8, null),
                new ItemCatalogo("AMULETO_SEGUNDA", "Amuleto de la segunda vuelta",
                        "Lo llevan los que volvieron a intentarlo despues de caer.",
                        Enums.TipoItem.APOYO, Enums.Rareza.EPICO, "O", 12, null)
        )));
    }

    // ------------------------------------------------------------------
    // HE-05-HU06: logros
    // ------------------------------------------------------------------

    private void cargarLogros() {
        if (logros.count() > 0) {
            return;
        }
        logros.saveAll(Objects.requireNonNull(List.of(
                new LogroCatalogo("PRIMER_PASO", "Primer paso",
                        "Cumpliste tu primera tarea en la fase de preparacion.", "*",
                        Enums.CondicionLogro.TAREAS_CUMPLIDAS, 1),
                new LogroCatalogo("CONSTANTE", "Constante",
                        "Diez tareas cumplidas. La montana empieza a cederte terreno.", "*",
                        Enums.CondicionLogro.TAREAS_CUMPLIDAS, 10),
                new LogroCatalogo("INQUEBRANTABLE", "Inquebrantable",
                        "Cincuenta tareas cumplidas sin abandonar el camino.", "*",
                        Enums.CondicionLogro.TAREAS_CUMPLIDAS, 50),
                new LogroCatalogo("PRIMER_ENEMIGO", "Primer enemigo",
                        "Venciste tu primera mazmorra.", "V",
                        Enums.CondicionLogro.MAZMORRAS_GANADAS, 1),
                new LogroCatalogo("CAZADOR", "Cazador de sombras",
                        "Cinco mazmorras superadas.", "V",
                        Enums.CondicionLogro.MAZMORRAS_GANADAS, 5),
                new LogroCatalogo("NIVEL_CINCO", "Reconocido",
                        "Tu avatar alcanzo el nivel 5.", "^",
                        Enums.CondicionLogro.NIVEL_ALCANZADO, 5),
                new LogroCatalogo("NIVEL_DIEZ", "Portador de nombre",
                        "Tu avatar alcanzo el nivel 10.", "^",
                        Enums.CondicionLogro.NIVEL_ALCANZADO, 10),
                new LogroCatalogo("RACHA_SIETE", "Siete dias en pie",
                        "Una racha de siete tareas cumplidas seguidas.", "R",
                        Enums.CondicionLogro.RACHA_TAREAS, 7),
                new LogroCatalogo("TRES_METAS", "Tres metas conquistadas",
                        "Superaste tres objetivos completos.", "C",
                        Enums.CondicionLogro.OBJETIVOS_SUPERADOS, 3)
        )));
    }

    // ------------------------------------------------------------------
    // HE-04: narrativa del mundo
    // ------------------------------------------------------------------

    private void cargarLore() {
        if (lore.count() > 0) {
            return;
        }
        lore.saveAll(Objects.requireNonNull(List.of(
                new FragmentoLore("LORE_01", 1, "El mar de las cenizas",
                        "Antes de la montana habia un mar, y en ese mar flotaba todo lo que "
                                + "el mundo no llego a hacer. Cada promesa roto se hundia y, "
                                + "al tocar el fondo, se volvia ceniza. Con los siglos la "
                                + "ceniza se apilo tanto que rompio la superficie: eso es la "
                                + "montana sagrada. No es roca. Es intencion acumulada.",
                        1),
                new FragmentoLore("LORE_02", 2, "Los que miran desde la cumbre",
                        "Los dioses de Room Mind no crearon nada. Solo subieron primero. "
                                + "Desde la cumbre reparten plazos y observan quien los "
                                + "respeta. El mas antiguo de ellos no tiene nombre propio: "
                                + "lo llaman el Que Cuenta los Dias, y nunca se ha "
                                + "equivocado en una cuenta.",
                        2),
                new FragmentoLore("LORE_03", 3, "El dios de las mentiras",
                        "Hubo un dios que se aburrio de contar dias y empezo a contar "
                                + "excusas. Descubrio que eran infinitas y que sabian mejor "
                                + "que la verdad. Desde entonces baja cuando alguien reclama "
                                + "una recompensa que no gano. No castiga por maldad: cobra "
                                + "lo que se llevo de mas, y se va.",
                        3),
                new FragmentoLore("LORE_04", 4, "El refugio a media ladera",
                        "A mitad de la subida hay una casa que nadie construyo. Dentro "
                                + "espera gente que subio antes y decidio quedarse para "
                                + "recibir a los que vienen detras. Dicen que el que pasa de "
                                + "largo por el refugio llega mas rapido a la mazmorra, y "
                                + "mas solo.",
                        4),
                new FragmentoLore("LORE_05", 5, "Lo que hay en la cumbre",
                        "Nadie que haya llegado arriba ha vuelto a contarlo, pero todos los "
                                + "relatos coinciden en una cosa: en la cumbre no hay un "
                                + "tesoro. Hay un espejo. Y el que se mira en el ve "
                                + "exactamente a la persona en la que se convirtio durante "
                                + "la subida.",
                        5),
                new FragmentoLore("LORE_06", 6, "La primera derrota",
                        "El Que Cuenta los Dias guarda un registro aparte: el de los que "
                                + "perdieron y volvieron. Es su favorito. Dice que las "
                                + "cenizas de una meta reintentada son las unicas que no "
                                + "pesan.",
                        6)
        )));
    }

    // ------------------------------------------------------------------
    // HE-09: refugio, personajes y dialogos
    // ------------------------------------------------------------------

    private void cargarRefugio() {
        if (personajes.count() > 0) {
            return;
        }
        personajes.saveAll(Objects.requireNonNull(List.of(
                new PersonajeRefugio("BRASA", "Brasa", "La que mantiene el fuego",
                        "Llego al refugio con una meta que nunca cumplio y se quedo "
                                + "cuidando el fuego para los demas. No pregunta como vas: "
                                + "lo nota en como entras por la puerta.",
                        "B", 3, "ANTORCHA_CENIZA", 3),
                new PersonajeRefugio("TOMO", "Tomo", "El que anota",
                        "Fue escriba en la Biblioteca Sumergida antes de que el agua "
                                + "subiera. Lleva la cuenta de cada tarea que cumples, "
                                + "incluso las que tu olvidas.",
                        "T", 5, "TINTA_PERSISTENTE", 5),
                new PersonajeRefugio("CALLO", "Callo", "El de las manos duras",
                        "Subio la montana tres veces y cayo tres veces. Es el unico que "
                                + "habla de la derrota sin bajar la voz.",
                        "C", 7, "AMULETO_SEGUNDA", 7),
                new PersonajeRefugio("VELA", "Vela", "La que cuenta los dias",
                        "Fue aprendiz del dios que cuenta los dias y renuncio al puesto. "
                                + "Ahora avisa a los demas cuando el plazo se les viene "
                                + "encima.",
                        "V", 2, "MAPA_RAIDO", 4),
                new PersonajeRefugio("HORNO", "Horno", "El que cocina",
                        "No da consejos. Da pan. Sostiene que casi todo el mundo se rinde "
                                + "con hambre.",
                        "H", 1, "PAN_REFUGIO", 1)
        )));

        dialogos.saveAll(Objects.requireNonNull(List.of(
                // Brasa
                new DialogoRefugio("BRASA", Enums.EstadoAnimo.BUEN_AVANCE,
                        "Vienes con olor a trabajo hecho. Sientate, el fuego esta alto hoy."),
                new DialogoRefugio("BRASA", Enums.EstadoAnimo.BUEN_AVANCE,
                        "Tu preparacion se nota en el paso. Sigue asi y la mazmorra te va a "
                                + "parecer un pasillo."),
                new DialogoRefugio("BRASA", Enums.EstadoAnimo.AVANCE_BAJO,
                        "El fuego no juzga a nadie. Pero lleva varios dias sin verte traer "
                                + "lena. Una tarea. Hoy. La que sea."),
                new DialogoRefugio("BRASA", Enums.EstadoAnimo.CERCA_DEL_PLAZO,
                        "Se te viene la fecha. No te pido milagros: pide lo que puedas "
                                + "cumplir y cumplelo."),
                new DialogoRefugio("BRASA", Enums.EstadoAnimo.TRAS_DERROTA,
                        "Caiste. Bien. Ahora sabes de que esta hecha la cosa. Acercate al "
                                + "fuego y despues volvemos a planear."),
                // Tomo
                new DialogoRefugio("TOMO", Enums.EstadoAnimo.BUEN_AVANCE,
                        "Tengo tus registros al dia. Si sigues este ritmo, el Guardian no "
                                + "va a tener de que agarrarse."),
                new DialogoRefugio("TOMO", Enums.EstadoAnimo.AVANCE_BAJO,
                        "Mi libro tiene mas renglones vacios que llenos esta semana. No lo "
                                + "digo para molestarte: lo digo porque se puede corregir."),
                new DialogoRefugio("TOMO", Enums.EstadoAnimo.CERCA_DEL_PLAZO,
                        "Faltan pocos dias. Prioriza: no todas las tareas valen igual en la "
                                + "mazmorra."),
                new DialogoRefugio("TOMO", Enums.EstadoAnimo.TRAS_DERROTA,
                        "Anote tu derrota, pero tambien lo que si cumpliste. Eso no se "
                                + "borra del libro."),
                // Callo
                new DialogoRefugio("CALLO", Enums.EstadoAnimo.BUEN_AVANCE,
                        "Te veo fuerte. Te voy a decir lo unico que importa: no cambies el "
                                + "plan por entusiasmo."),
                new DialogoRefugio("CALLO", Enums.EstadoAnimo.AVANCE_BAJO,
                        "Yo tambien tuve semanas asi. La diferencia entre tu y el que no "
                                + "vuelve es que tu estas aqui parado hablando conmigo."),
                new DialogoRefugio("CALLO", Enums.EstadoAnimo.CERCA_DEL_PLAZO,
                        "Si no te alcanza, no mientas en el registro. Perder limpio duele "
                                + "menos que ganar sucio."),
                new DialogoRefugio("CALLO", Enums.EstadoAnimo.TRAS_DERROTA,
                        "Tres veces cai yo. Mirame: sigo aqui. Define plazo nuevo y "
                                + "arranca."),
                // Vela
                new DialogoRefugio("VELA", Enums.EstadoAnimo.BUEN_AVANCE,
                        "Vas con tiempo de sobra. Aprovecha para adelantar lo que mas te "
                                + "cuesta."),
                new DialogoRefugio("VELA", Enums.EstadoAnimo.AVANCE_BAJO,
                        "Te quedan menos dias de los que crees. Lo digo yo, que los contaba "
                                + "para el de arriba."),
                new DialogoRefugio("VELA", Enums.EstadoAnimo.CERCA_DEL_PLAZO,
                        "La fecha esta encima. Respira. Haz lo de hoy y nada mas."),
                new DialogoRefugio("VELA", Enums.EstadoAnimo.TRAS_DERROTA,
                        "El plazo paso, no el mundo. Pon una fecha nueva y que esta vez la "
                                + "cuenta la lleves tu."),
                // Horno
                new DialogoRefugio("HORNO", Enums.EstadoAnimo.BUEN_AVANCE,
                        "Come. Los que avanzan tambien tienen que comer."),
                new DialogoRefugio("HORNO", Enums.EstadoAnimo.AVANCE_BAJO,
                        "Pan. Despues hablamos de tareas."),
                new DialogoRefugio("HORNO", Enums.EstadoAnimo.CERCA_DEL_PLAZO,
                        "Nadie sube con el estomago vacio. Toma, y sube."),
                new DialogoRefugio("HORNO", Enums.EstadoAnimo.TRAS_DERROTA,
                        "Esto lo guardaba para hoy. Siempre guardo para los que vuelven.")
        )));
    }

    private void cargarCaidos() {
        if (caidos.count() > 0) {
            return;
        }
        caidos.saveAll(Objects.requireNonNull(List.of(
                new Caido("SIRA", "Sira la de los cien comienzos",
                        "Subio la montana cien veces y cien veces cambio de objetivo a mitad "
                                + "de camino. Tenia talento para empezar como nadie en el "
                                + "mundo. En su tumba hay cien primeros pasos y ningun "
                                + "segundo.",
                        "Cambiaba la meta cada vez que se ponia dificil.", "s", 2),
                new Caido("MARO", "Maro el que lo hizo todo en una noche",
                        "Dejo las tareas de tres meses para la ultima noche antes del plazo. "
                                + "Llego a la mazmorra con los ojos rojos y las manos "
                                + "temblando. El Guardian ni se movio: no hizo falta.",
                        "Confundio esfuerzo con prisa.", "r", 3),
                new Caido("LENTO", "El que iba a empezar el lunes",
                        "Nadie recuerda su nombre porque nunca llego a registrar un "
                                + "objetivo. Pasaba los dias en la orilla del mar de las "
                                + "cenizas puliendo el plan perfecto para empezar el lunes.",
                        "Esperaba el momento ideal.", "l", 1),
                new Caido("FINA", "Fina la que mintio al dios",
                        "Marco cumplidas todas sus tareas en un solo minuto para subir de "
                                + "nivel antes del plazo. El dios de las mentiras no se "
                                + "enojo: solo le quito exactamente lo que no habia ganado, "
                                + "y eso era todo.",
                        "Reclamo una recompensa que no habia ganado.", "f", 3),
                new Caido("BRUN", "Brun el que subio solo",
                        "Paso de largo por el refugio cada vez. Decia que hablar con los "
                                + "demas era perder tiempo de preparacion. Llego mas rapido "
                                + "que nadie y se quedo sin nadie que le dijera que ya era "
                                + "suficiente.",
                        "Nunca pidio ayuda.", "b", 4)
        )));
    }

    // ------------------------------------------------------------------
    // HE-12: eventos especiales
    // ------------------------------------------------------------------

    private void cargarEventos() {
        if (eventos.count() > 0) {
            return;
        }
        eventos.saveAll(Objects.requireNonNull(List.of(
                new EventoCatalogo("VIENTO_CENIZA", "Viento de ceniza",
                        "Un viento sube de la orilla y te empuja ladera arriba. Si lo "
                                + "aprovechas ahora, el esfuerzo de hoy cuenta doble.",
                        Enums.TipoEfecto.BONO_EXPERIENCIA, 60, null, 25, "~", 4),
                new EventoCatalogo("MERCADER_NIEBLA", "El mercader de la niebla",
                        "Aparece una figura con un fardo a la espalda. No pide nada a "
                                + "cambio, lo cual deberia preocuparte, pero el item es real.",
                        Enums.TipoEfecto.ENTREGA_ITEM, 0, "MAPA_RAIDO", 18, "?", 7),
                new EventoCatalogo("GRIETA_DUDA", "La grieta de la duda",
                        "El camino se abre y, al fondo, escuchas tu propia voz diciendote "
                                + "que no vas a lograrlo. Cruzarla da ventaja; rodearla no "
                                + "cuesta nada.",
                        Enums.TipoEfecto.RETO_TEMPORAL, 90, null, 15, "!", 9),
                new EventoCatalogo("ECO_CUMBRE", "Eco de la cumbre",
                        "Un sonido baja desde arriba y por un momento sientes que alguien "
                                + "lleva la cuenta de tu esfuerzo. Y la lleva.",
                        Enums.TipoEfecto.BONO_EXPERIENCIA, 35, null, 22, "^", 5),
                new EventoCatalogo("HOGUERA_AJENA", "Hoguera ajena",
                        "Encuentras los restos tibios de la hoguera de alguien que subio "
                                + "antes. Junto a las brasas quedo algo que ya no le sirve.",
                        Enums.TipoEfecto.ENTREGA_ITEM, 0, "ANTORCHA_CENIZA", 20, "o", 6)
        )));
    }

    // ------------------------------------------------------------------
    // HE-11-HU02: tareas sugeridas por categoria
    // ------------------------------------------------------------------

    private void cargarPlantillasTarea() {
        if (plantillas.count() > 0) {
            return;
        }
        plantillas.saveAll(Objects.requireNonNull(List.of(
                // Estudios
                new PlantillaTarea("ESTUDIOS", "Estudiar 45 minutos sin interrupciones",
                        Enums.Periodicidad.DIARIA, 12),
                new PlantillaTarea("ESTUDIOS", "Resolver los ejercicios del tema de la semana",
                        Enums.Periodicidad.SEMANAL, 30),
                new PlantillaTarea("ESTUDIOS", "Repasar lo visto y resumirlo con mis palabras",
                        Enums.Periodicidad.SEMANAL, 25),
                new PlantillaTarea("ESTUDIOS", "Presentar un simulacro o autoevaluacion",
                        Enums.Periodicidad.MENSUAL, 60),
                // Economicas
                new PlantillaTarea("ECONOMICAS", "Registrar todos los gastos del dia",
                        Enums.Periodicidad.DIARIA, 10),
                new PlantillaTarea("ECONOMICAS", "Separar el monto de ahorro de la semana",
                        Enums.Periodicidad.SEMANAL, 35),
                new PlantillaTarea("ECONOMICAS", "Revisar el presupuesto y ajustarlo",
                        Enums.Periodicidad.MENSUAL, 55),
                // Idiomas
                new PlantillaTarea("IDIOMAS", "Practicar 20 minutos de vocabulario",
                        Enums.Periodicidad.DIARIA, 10),
                new PlantillaTarea("IDIOMAS", "Sostener una conversacion o grabarme hablando",
                        Enums.Periodicidad.SEMANAL, 32),
                new PlantillaTarea("IDIOMAS", "Ver un capitulo o leer un texto sin subtitulos",
                        Enums.Periodicidad.SEMANAL, 28),
                new PlantillaTarea("IDIOMAS", "Hacer una prueba de nivel",
                        Enums.Periodicidad.MENSUAL, 50),
                // Habilidades blandas
                new PlantillaTarea("BLANDAS", "Cumplir el habito del dia",
                        Enums.Periodicidad.DIARIA, 10),
                new PlantillaTarea("BLANDAS", "Hacer ejercicio al menos 30 minutos",
                        Enums.Periodicidad.DIARIA, 14),
                new PlantillaTarea("BLANDAS", "Revisar como me fue en la semana y anotarlo",
                        Enums.Periodicidad.SEMANAL, 26),
                // Proyectos
                new PlantillaTarea("PROYECTOS", "Avanzar una tarea concreta del proyecto",
                        Enums.Periodicidad.DIARIA, 14),
                new PlantillaTarea("PROYECTOS", "Cerrar un entregable de la semana",
                        Enums.Periodicidad.SEMANAL, 38),
                new PlantillaTarea("PROYECTOS", "Mostrar el avance a alguien y pedir "
                        + "retroalimentacion", Enums.Periodicidad.MENSUAL, 58)
        )));
    }
}
