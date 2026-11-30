/**
 * Backend simulado de Room Mind.
 *
 * Reproduce en memoria el comportamiento de la API para que el prototipo
 * navegable funcione sin servidor ni base de datos: sirve para mostrarle el
 * recorrido completo al equipo desde un enlace, y para probar la interfaz
 * mientras el backend no esta levantado.
 *
 * Se activa con la variable de entorno VITE_MODO_DEMO=true.
 */

type Json = Record<string, unknown>;

const HOY = new Date();

function dia(desplazamiento: number): string {
  const fecha = new Date(HOY.getTime() + desplazamiento * 86400000);
  return fecha.toISOString().slice(0, 10);
}

function instante(desplazamientoDias: number): string {
  return new Date(HOY.getTime() + desplazamientoDias * 86400000).toISOString();
}

// ---------------------------------------------------------------------------
// Catalogos
// ---------------------------------------------------------------------------

const CATEGORIAS = [
  {
    codigo: "ESTUDIOS",
    nombre: "Estudios",
    descripcion:
      "Carreras, cursos, certificaciones y todo lo que exige sentarse a aprender.",
    dificultadBase: 62,
    ambienteMazmorra: "La Biblioteca Sumergida",
    icono: "L",
    color: "#58a6ff",
    ventanaCumplimientoHoras: 36,
    requiereEvidencia: false,
  },
  {
    codigo: "ECONOMICAS",
    nombre: "Metas económicas",
    descripcion: "Ahorro, deudas, ingresos y orden en las finanzas personales.",
    dificultadBase: 70,
    ambienteMazmorra: "La Boveda de Ceniza",
    icono: "$",
    color: "#e3b341",
    ventanaCumplimientoHoras: 48,
    requiereEvidencia: true,
  },
  {
    codigo: "IDIOMAS",
    nombre: "Idiomas",
    descripcion: "Aprender o sostener una lengua distinta a la propia.",
    dificultadBase: 55,
    ambienteMazmorra: "La Torre de las Lenguas Rotas",
    icono: "A",
    color: "#bc8cff",
    ventanaCumplimientoHoras: 36,
    requiereEvidencia: false,
  },
  {
    codigo: "BLANDAS",
    nombre: "Habilidades blandas",
    descripcion: "Hábitos, disciplina, comunicacion, cuerpo y mente.",
    dificultadBase: 50,
    ambienteMazmorra: "El Espejo del Mar",
    icono: "S",
    color: "#7ee787",
    ventanaCumplimientoHoras: 24,
    requiereEvidencia: false,
  },
  {
    codigo: "PROYECTOS",
    nombre: "Proyectos personales",
    descripcion: "Construir algo propio: una app, un libro, un negocio, una obra.",
    dificultadBase: 66,
    ambienteMazmorra: "El Taller Derrumbado",
    icono: "P",
    color: "#f0883e",
    ventanaCumplimientoHoras: 48,
    requiereEvidencia: true,
  },
];

const DIFICULTADES = [
  { codigo: "CACHORRITO", nombre: "Cachorrito", multiplicadorExperiencia: 0.8, orden: 1, icono: "o", color: "#7ee787" },
  { codigo: "FACIL", nombre: "Fácil", multiplicadorExperiencia: 1.0, orden: 2, icono: "o", color: "#9be9a8" },
  { codigo: "NORMAL", nombre: "Normal", multiplicadorExperiencia: 1.3, orden: 3, icono: "x", color: "#e3b341" },
  { codigo: "DIFICIL", nombre: "Difícil", multiplicadorExperiencia: 1.7, orden: 4, icono: "x", color: "#f0883e" },
  { codigo: "SANGRE", nombre: "Vas a llorar sangre", multiplicadorExperiencia: 2.2, orden: 5, icono: "X", color: "#f85149" },
];

const CLASES = [
  { codigo: "GUERRERO", nombre: "Guerrero", descripcion: "Resiste donde otros abandonan. Gana ventaja cuando el plazo aprieta.", bonoPreparacion: 10, estiloVisual: "rojo", icono: "@" },
  { codigo: "MAGO", nombre: "Mago", descripcion: "Convierte el conocimiento en poder. Favorece estudios e idiomas.", bonoPreparacion: 8, estiloVisual: "violeta", icono: "%" },
  { codigo: "EXPLORADOR", nombre: "Explorador", descripcion: "Avanza poco a poco, pero nunca se detiene. Premia la constancia diaria.", bonoPreparacion: 12, estiloVisual: "verde", icono: "&" },
  { codigo: "ARTESANO", nombre: "Artesano", descripcion: "Construye con las manos lo que imagina. Favorece proyectos largos.", bonoPreparacion: 9, estiloVisual: "ambar", icono: "#" },
  { codigo: "GUARDIAN", nombre: "Guardián", descripcion: "Protege lo que ya ganó. Reduce la penalización al ser derrotado.", bonoPreparacion: 7, estiloVisual: "azul", icono: "+" },
];

const ITEMS: Record<string, { nombre: string; descripcion: string; tipo: string; rareza: string; icono: string; bonoMazmorra: number }> = {
  ANTORCHA_CENIZA: { nombre: "Antorcha de ceniza", descripcion: "Arde con lo que ya se quemó. Ilumina una etapa más de la mazmorra.", tipo: "APOYO", rareza: "COMUN", icono: "i", bonoMazmorra: 5 },
  CUERDA_HABITO: { nombre: "Cuerda del hábito", descripcion: "Trenzada con días repetidos. Sostiene al que resbala en la subida.", tipo: "APOYO", rareza: "COMUN", icono: "n", bonoMazmorra: 6 },
  TINTA_PERSISTENTE: { nombre: "Tinta persistente", descripcion: "No se borra ni con el agua de la Biblioteca Sumergida.", tipo: "APOYO", rareza: "RARO", icono: "t", bonoMazmorra: 9 },
  MONEDA_HONESTA: { nombre: "Moneda honesta", descripcion: "La única que el Acreedor acepta sin discutir.", tipo: "APOYO", rareza: "RARO", icono: "o", bonoMazmorra: 10 },
  ESPEJO_LIMPIO: { nombre: "Espejo limpio", descripcion: "Te muestra como eres hoy, no como prometiste ser.", tipo: "APOYO", rareza: "EPICO", icono: "0", bonoMazmorra: 14 },
  MARTILLO_TERMINAR: { nombre: "Martillo de terminar", descripcion: "Pesa más al principio de la obra que al final.", tipo: "APOYO", rareza: "EPICO", icono: "T", bonoMazmorra: 15 },
  CORONA_CUMBRE: { nombre: "Corona de la cumbre", descripcion: "Solo cae de los enemigos que hacen llorar sangre.", tipo: "TROFEO", rareza: "LEGENDARIO", icono: "W", bonoMazmorra: 20 },
  PAN_REFUGIO: { nombre: "Pan del refugio", descripcion: "Sabe a que alguien te esperaba. Devuelve el animo perdido.", tipo: "CONSUMIBLE", rareza: "COMUN", icono: "=", bonoMazmorra: 4 },
  MAPA_RAIDO: { nombre: "Mapa raído", descripcion: "Marca los lugares donde otros se rindieron, para que tu no.", tipo: "APOYO", rareza: "RARO", icono: "m", bonoMazmorra: 8 },
  AMULETO_SEGUNDA: { nombre: "Amuleto de la segunda vuelta", descripcion: "Lo llevan los que volvieron a intentarlo después de caer.", tipo: "APOYO", rareza: "EPICO", icono: "O", bonoMazmorra: 12 },
};

const LOGROS = [
  { codigo: "PRIMER_PASO", nombre: "Primer paso", descripcion: "Cumpliste tu primera tarea en la fase de preparación.", icono: "*", condicion: "TAREAS_CUMPLIDAS", valorRequerido: 1 },
  { codigo: "CONSTANTE", nombre: "Constante", descripcion: "Diez tareas cumplidas. La montaña empieza a cederte terreno.", icono: "*", condicion: "TAREAS_CUMPLIDAS", valorRequerido: 10 },
  { codigo: "INQUEBRANTABLE", nombre: "Inquebrantable", descripcion: "Cincuenta tareas cumplidas sin abandonar el camino.", icono: "*", condicion: "TAREAS_CUMPLIDAS", valorRequerido: 50 },
  { codigo: "PRIMER_ENEMIGO", nombre: "Primer enemigo", descripcion: "Venciste tu primera mazmorra.", icono: "V", condicion: "MAZMORRAS_GANADAS", valorRequerido: 1 },
  { codigo: "CAZADOR", nombre: "Cazador de sombras", descripcion: "Cinco mazmorras superadas.", icono: "V", condicion: "MAZMORRAS_GANADAS", valorRequerido: 5 },
  { codigo: "NIVEL_CINCO", nombre: "Reconocido", descripcion: "Tu avatar alcanzó el nivel 5.", icono: "^", condicion: "NIVEL_ALCANZADO", valorRequerido: 5 },
  { codigo: "NIVEL_DIEZ", nombre: "Portador de nombre", descripcion: "Tu avatar alcanzó el nivel 10.", icono: "^", condicion: "NIVEL_ALCANZADO", valorRequerido: 10 },
  { codigo: "RACHA_SIETE", nombre: "Siete días en pie", descripcion: "Una racha de siete tareas cumplidas seguidas.", icono: "R", condicion: "RACHA_TAREAS", valorRequerido: 7 },
  { codigo: "TRES_METAS", nombre: "Tres metas conquistadas", descripcion: "Superaste tres objetivos completos.", icono: "C", condicion: "OBJETIVOS_SUPERADOS", valorRequerido: 3 },
];

const LORE = [
  { codigo: "LORE_01", orden: 1, nivelMontana: 1, titulo: "El mar de las cenizas", cuerpo: "Antes de la montaña había un mar, y en ese mar flotaba todo lo que el mundo no llegó a hacer. Cada promesa rota se hundía y, al tocar el fondo, se volvía ceniza. Con los siglos la ceniza se apiló tanto que rompió la superficie: eso es la montaña sagrada. No es roca. Es intención acumulada." },
  { codigo: "LORE_02", orden: 2, nivelMontana: 2, titulo: "Los que miran desde la cumbre", cuerpo: "Los dioses de Room Mind no crearon nada. Solo subieron primero. Desde la cumbre reparten plazos y observan quién los respeta. El más antiguo de ellos no tiene nombre propio: lo llaman el Que Cuenta los Días, y nunca se ha equivocado en una cuenta." },
  { codigo: "LORE_03", orden: 3, nivelMontana: 3, titulo: "El dios de las mentiras", cuerpo: "Hubo un dios que se aburrió de contar días y empezó a contar excusas. Descubrió que eran infinitas y que sabían mejor que la verdad. Desde entonces baja cuando alguien reclama una recompensa que no ganó. No castiga por maldad: cobra lo que se llevó de más, y se va." },
  { codigo: "LORE_04", orden: 4, nivelMontana: 4, titulo: "El refugio a media ladera", cuerpo: "A mitad de la subida hay una casa que nadie construyó. Dentro espera gente que subió antes y decidió quedarse para recibir a los que vienen detrás. Dicen que el que pasa de largo por el refugio llega más rápido a la mazmorra, y más solo." },
  { codigo: "LORE_05", orden: 5, nivelMontana: 5, titulo: "Lo que hay en la cumbre", cuerpo: "Nadie que haya llegado arriba ha vuelto a contarlo, pero todos los relatos coinciden en una cosa: en la cumbre no hay un tesoro. Hay un espejo. Y el que se mira en él ve exactamente a la persona en la que se convirtió durante la subida." },
  { codigo: "LORE_06", orden: 6, nivelMontana: 6, titulo: "La primera derrota", cuerpo: "El Que Cuenta los Días guarda un registro aparte: el de los que perdieron y volvieron. Es su favorito. Dice que las cenizas de una meta reintentada son las únicas que no pesan." },
];

const PERSONAJES = [
  { codigo: "BRASA", nombre: "Brasa", rol: "La que mantiene el fuego", descripcion: "Llegó al refugio con una meta que nunca cumplió y se quedó cuidando el fuego para los demás. No pregunta cómo vas: lo nota en cómo entras por la puerta.", sprite: "B", rachaRequerida: 3, itemEntrega: "ANTORCHA_CENIZA", cumpleCondicion: true, diasParaProximaEntrega: 0 },
  { codigo: "TOMO", nombre: "Tomo", rol: "El que anota", descripcion: "Fue escriba en la Biblioteca Sumergida antes de que el agua subiera. Lleva la cuenta de cada tarea que cumples, incluso las que tú olvidas.", sprite: "T", rachaRequerida: 5, itemEntrega: "TINTA_PERSISTENTE", cumpleCondicion: false, diasParaProximaEntrega: 0 },
  { codigo: "CALLO", nombre: "Callo", rol: "El de las manos duras", descripcion: "Subió la montaña tres veces y cayó tres veces. Es el único que habla de la derrota sin bajar la voz.", sprite: "C", rachaRequerida: 7, itemEntrega: "AMULETO_SEGUNDA", cumpleCondicion: false, diasParaProximaEntrega: 0 },
  { codigo: "VELA", nombre: "Vela", rol: "La que cuenta los días", descripcion: "Fue aprendiz del dios que cuenta los días y renunció al puesto. Ahora avisa a los demás cuando el plazo se les viene encima.", sprite: "V", rachaRequerida: 2, itemEntrega: "MAPA_RAIDO", cumpleCondicion: true, diasParaProximaEntrega: 2 },
  { codigo: "HORNO", nombre: "Horno", rol: "El que cocina", descripcion: "No da consejos. Da pan. Sostiene que casi todo el mundo se rinde con hambre.", sprite: "H", rachaRequerida: 1, itemEntrega: "PAN_REFUGIO", cumpleCondicion: true, diasParaProximaEntrega: 0 },
];

const DIALOGOS: Record<string, string[]> = {
  BRASA: ["Vienes con olor a trabajo hecho. Siéntate, el fuego está alto hoy.", "Tu preparación se nota en el paso. Sigue así y la mazmorra te va a parecer un pasillo."],
  TOMO: ["Tengo tus registros al día. Si sigues este ritmo, el Guardián no va a tener de que agarrarse."],
  CALLO: ["Te veo fuerte. Te voy a decir lo único que importa: no cambies el plan por entusiasmo."],
  VELA: ["Vas con tiempo de sobra. Aprovecha para adelantar lo que más te cuesta."],
  HORNO: ["Come. Los que avanzan también tienen que comer."],
};

const CAIDOS = [
  { codigo: "SIRA", nombre: "Sira la de los cien comienzos", historia: "Subió la montaña cien veces y cien veces cambió de objetivo a mitad de camino. Tenía talento para empezar como nadie en el mundo. En su tumba hay cien primeros pasos y ningún segundo.", motivoCaida: "Cambiaba la meta cada vez que se ponía difícil.", sprite: "s", nivelMontana: 2 },
  { codigo: "MARO", nombre: "Maro el que lo hizo todo en una noche", historia: "Dejó las tareas de tres meses para la última noche antes del plazo. Llegó a la mazmorra con los ojos rojos y las manos temblando. El Guardián ni se movió: no hizo falta.", motivoCaida: "Confundió esfuerzo con prisa.", sprite: "r", nivelMontana: 3 },
  { codigo: "LENTO", nombre: "El que iba a empezar el lunes", historia: "Nadie recuerda su nombre porque nunca llegó a registrar un objetivo. Pasaba los días en la orilla del mar de las cenizas puliendo el plan perfecto para empezar el lunes.", motivoCaida: "Esperaba el momento ideal.", sprite: "l", nivelMontana: 1 },
  { codigo: "FINA", nombre: "Fina la que mintió al dios", historia: "Marcó como cumplidas todas sus tareas en un solo minuto para subir de nivel antes del plazo. El dios de las mentiras no se enojó: solo le quitó exactamente lo que no había ganado, y eso era todo.", motivoCaida: "Reclamó una recompensa que no había ganado.", sprite: "f", nivelMontana: 3 },
  { codigo: "BRUN", nombre: "Brun el que subió solo", historia: "Pasó de largo por el refugio cada vez. Decía que hablar con los demás era perder tiempo de preparación. Llegó más rápido que nadie y se quedó sin nadie que le dijera que ya era suficiente.", motivoCaida: "Nunca pidió ayuda.", sprite: "b", nivelMontana: 4 },
];

const PLANTILLAS: Record<string, Array<{ titulo: string; periodicidad: string; experienciaBase: number }>> = {
  ESTUDIOS: [
    { titulo: "Estudiar 45 minutos sin interrupciones", periodicidad: "DIARIA", experienciaBase: 12 },
    { titulo: "Resolver los ejercicios del tema de la semana", periodicidad: "SEMANAL", experienciaBase: 30 },
    { titulo: "Repasar lo visto y resumirlo con mis palabras", periodicidad: "SEMANAL", experienciaBase: 25 },
    { titulo: "Presentar un simulacro o autoevaluacion", periodicidad: "MENSUAL", experienciaBase: 60 },
  ],
  ECONOMICAS: [
    { titulo: "Registrar todos los gastos del día", periodicidad: "DIARIA", experienciaBase: 10 },
    { titulo: "Separar el monto de ahorro de la semana", periodicidad: "SEMANAL", experienciaBase: 35 },
    { titulo: "Revisar el presupuesto y ajustarlo", periodicidad: "MENSUAL", experienciaBase: 55 },
  ],
  IDIOMAS: [
    { titulo: "Practicar 20 minutos de vocabulario", periodicidad: "DIARIA", experienciaBase: 10 },
    { titulo: "Sostener una conversacion o grabarme hablando", periodicidad: "SEMANAL", experienciaBase: 32 },
    { titulo: "Ver un capitulo o leer un texto sin subtitulos", periodicidad: "SEMANAL", experienciaBase: 28 },
  ],
  BLANDAS: [
    { titulo: "Cumplir el hábito del día", periodicidad: "DIARIA", experienciaBase: 10 },
    { titulo: "Hacer ejercicio al menos 30 minutos", periodicidad: "DIARIA", experienciaBase: 14 },
    { titulo: "Revisar como me fue en la semana y anotarlo", periodicidad: "SEMANAL", experienciaBase: 26 },
  ],
  PROYECTOS: [
    { titulo: "Avanzar una tarea concreta del proyecto", periodicidad: "DIARIA", experienciaBase: 14 },
    { titulo: "Cerrar un entregable de la semana", periodicidad: "SEMANAL", experienciaBase: 38 },
    { titulo: "Mostrar el avance a alguien y pedir retroalimentacion", periodicidad: "MENSUAL", experienciaBase: 58 },
  ],
};

// ---------------------------------------------------------------------------
// Estado mutable de la demostracion
// ---------------------------------------------------------------------------

interface TareaDemo {
  id: number;
  objetivoId: number;
  titulo: string;
  periodicidad: string;
  estado: string;
  periodoInicio: string;
  periodoFin: string;
  experienciaBase: number;
  fechaCumplimiento: string | null;
  evidencia: string | null;
  requiereEvidencia: boolean;
  secuencia: number;
}

interface ObjetivoDemo {
  id: number;
  titulo: string;
  descripcion: string;
  estado: string;
  categoriaCodigo: string;
  dificultadCodigo: string;
  fechaLimite: string;
  fechaCreacion: string;
  nivelPreparacion: number;
  enemigoNombre: string;
  enemigoBiografia: string;
  nivelMontana: number;
  mapaX: number;
  mapaY: number;
  intentos: Json[];
}

const CLAVE_TEMA_DEMO = "roommind.demo.tema";

function leerTemaDemo() {
  try {
    return localStorage.getItem(CLAVE_TEMA_DEMO) === "CLARO" ? "CLARO" : "OSCURO";
  } catch {
    return "OSCURO";
  }
}

const estado = {
  usuario: {
    id: 1,
    nombre: "Viajero",
    correo: "demo@roommind.app",
    foto: null as string | null,
    fechaRegistro: instante(-38),
    tema: leerTemaDemo(),
    sonidoActivo: true,
    notificarMisiones: true,
    notificarLogros: true,
    notificarRecordatorios: true,
    antelacionRecordatorioHoras: 48,
    penalizado: false,
    tareasParaRedencion: 0,
  },
  avatar: {
    id: 1,
    nombre: "Viajero",
    claseCodigo: "EXPLORADOR",
    nivel: 6,
    experiencia: 1620,
    etapaVisual: 3,
    tonoPiel: "medio",
    colorCabello: "castano",
    colorOjos: "miel",
    rasgo: "cicatriz",
    fechaCreacion: instante(-38),
  },
  objetivos: [] as ObjetivoDemo[],
  tareas: [] as TareaDemo[],
  inventario: [
    { id: 1, codigo: "ANTORCHA_CENIZA", cantidad: 2, equipado: true, origen: "REFUGIO", detalleOrigen: "Entregado por Brasa", fechaObtencion: instante(-9) },
    { id: 2, codigo: "TINTA_PERSISTENTE", cantidad: 1, equipado: true, origen: "MISION", detalleOrigen: "Tarea cumplida: Estudiar 45 minutos sin interrupciones", fechaObtencion: instante(-5) },
    { id: 3, codigo: "MAPA_RAIDO", cantidad: 1, equipado: false, origen: "EVENTO", detalleOrigen: "El mercader de la niebla", fechaObtencion: instante(-3) },
    { id: 4, codigo: "MARTILLO_TERMINAR", cantidad: 1, equipado: false, origen: "MAZMORRA", detalleOrigen: "Victoria sobre El Mudo de Inglés B2", fechaObtencion: instante(-12) },
  ],
  logros: ["PRIMER_PASO", "CONSTANTE", "PRIMER_ENEMIGO", "NIVEL_CINCO"] as string[],
  fragmentos: ["LORE_01", "LORE_02"] as string[],
  eventos: [
    { id: 1, codigo: "VIENTO_CENIZA", estado: "ACEPTADO", fechaAparicion: instante(-6), fechaRespuesta: instante(-6), resultado: "Obtuviste 60 de experiencia extra.", objetivoId: 1 },
    { id: 2, codigo: "MERCADER_NIEBLA", estado: "ACEPTADO", fechaAparicion: instante(-3), fechaRespuesta: instante(-3), resultado: "Recibiste un ítem: MAPA_RAIDO.", objetivoId: 1 },
    { id: 3, codigo: "GRIETA_DUDA", estado: "RECHAZADO", fechaAparicion: instante(-2), fechaRespuesta: instante(-2), resultado: "Decidiste seguir tu camino sin participar.", objetivoId: 1 },
  ] as Json[],
  eventoPendiente: {
    id: 4,
    codigo: "ECO_CUMBRE",
    nombre: "Eco de la cumbre",
    descripcion:
      "Un sonido baja desde arriba y por un momento sientes que alguien lleva la cuenta de tu esfuerzo. Y la lleva.",
    sprite: "^",
    tipoEfecto: "BONO_EXPERIENCIA",
    estado: "PENDIENTE",
    fechaAparicion: instante(0),
    fechaRespuesta: null,
    resultado: null,
    objetivoId: 1,
  } as Json | null,
  sospechas: [
    {
      id: 1,
      regla: "CIERRE_INMEDIATO",
      motivo: "Se cerró una tarea semanal el mismo día en que se creó el objetivo.",
      evidencia: "Objetivo creado el " + dia(-1) + " y tarea 'Cerrar un entregable de la semana' marcada como cumplida hoy.",
      estado: "EN_REVISION",
      fechaDeteccion: instante(0),
      fechaLimiteRespuesta: instante(2),
      horasParaResponder: 47,
      experienciaRevertida: 0,
      objetivoId: 3,
      tareaId: 0,
      aviso: "El sistema no aplica ningún castigo hasta que confirmes o venza el plazo de revisión.",
    },
  ] as Json[],
  notificaciones: [
    { id: 1, tipo: "MISION", titulo: "La mazmorra de Inglés B2 está abierta", mensaje: "Llegó la fecha límite. El Mudo de Inglés B2 te espera.", icono: "X", leida: false, fecha: instante(0) },
    { id: 2, tipo: "LOGRO", titulo: "Subiste al nivel 6", mensaje: "Escalador: las manos se te han endurecido.", icono: "^", leida: false, fecha: instante(-1) },
    { id: 3, tipo: "RECORDATORIO", titulo: "Calculo diferencial vence pronto", mensaje: "Quedan 9 días y tu preparación va en 68/100.", icono: "!", leida: true, fecha: instante(-2) },
    { id: 4, tipo: "SOSPECHA", titulo: "Revisa tu último registro", mensaje: "Se cerró una tarea semanal el mismo día en que se creó el objetivo.", icono: "!", leida: false, fecha: instante(0) },
  ] as Json[],
  siguienteId: 100,
};

// --- Objetivos y tareas de ejemplo ---------------------------------------

function crearTareas(
  objetivoId: number,
  definiciones: Array<{ titulo: string; periodicidad: string; experienciaBase: number }>,
  desde: number,
  hasta: number,
  cumplidas: number,
  requiereEvidencia: boolean,
): void {
  let secuencia = 1;
  let yaCumplidas = 0;
  for (const definicion of definiciones) {
    const paso =
      definicion.periodicidad === "DIARIA" ? 1 : definicion.periodicidad === "SEMANAL" ? 7 : 30;
    for (let offset = desde; offset <= hasta; offset += paso) {
      const vencido = offset + paso - 1 < 0;
      let estadoTarea = "PENDIENTE";
      if (vencido) {
        if (yaCumplidas < cumplidas) {
          estadoTarea = "CUMPLIDA";
          yaCumplidas++;
        } else {
          estadoTarea = "INCUMPLIDA";
        }
      }
      estado.tareas.push({
        id: estado.siguienteId++,
        objetivoId,
        titulo: definicion.titulo,
        periodicidad: definicion.periodicidad,
        estado: estadoTarea,
        periodoInicio: dia(offset),
        periodoFin: dia(Math.min(offset + paso - 1, hasta)),
        experienciaBase: definicion.experienciaBase,
        fechaCumplimiento: estadoTarea === "CUMPLIDA" ? instante(offset) : null,
        evidencia: estadoTarea === "CUMPLIDA" ? "Lo hice y lo anote." : null,
        requiereEvidencia,
        secuencia: secuencia++,
      });
    }
  }
}

function sembrar(): void {
  estado.objetivos = [
    {
      id: 1,
      titulo: "Aprobar calculo diferencial",
      descripcion: "Pasar la materia con nota tranquila, sin llegar al final ahogado.",
      estado: "PREPARACION",
      categoriaCodigo: "ESTUDIOS",
      dificultadCodigo: "DIFICIL",
      fechaLimite: dia(9),
      fechaCreacion: instante(-21),
      nivelPreparacion: 68,
      enemigoNombre: "El Guardián de Aprobar calculo diferencial",
      enemigoBiografia:
        "Nacio de todas las paginas que alguien juro leer y nunca abrio. Habita la Biblioteca Sumergida, donde el agua borra los apuntes de los que llegaron sin preparación. No ataca: espera, y el tiempo hace el resto.",
      nivelMontana: 1,
      mapaX: 32,
      mapaY: 44,
      intentos: [],
    },
    {
      id: 2,
      titulo: "Inglés B2",
      descripcion: "Sostener una conversacion de media hora sin trabarme.",
      estado: "MAZMORRA_DISPONIBLE",
      categoriaCodigo: "IDIOMAS",
      dificultadCodigo: "NORMAL",
      fechaLimite: dia(0),
      fechaCreacion: instante(-30),
      nivelPreparacion: 82,
      enemigoNombre: "El Mudo de Inglés B2",
      enemigoBiografia:
        "Un día tuvo mil palabras y las perdio todas por no usarlas. Ahora arrebata las palabras de quien llega a su torre sin haberlas practicado. Solo retrocede ante quien le habla todos los días.",
      nivelMontana: 2,
      mapaX: 62,
      mapaY: 30,
      intentos: [],
    },
    {
      id: 3,
      titulo: "Terminar el MVP de Room Mind",
      descripcion: "Dejar el prototipo funcionando y presentable para la sustentacion.",
      estado: "PREPARACION",
      categoriaCodigo: "PROYECTOS",
      dificultadCodigo: "SANGRE",
      fechaLimite: dia(2),
      fechaCreacion: instante(-14),
      nivelPreparacion: 41,
      enemigoNombre: "El Inacabado de Terminar el MVP de Room Mind",
      enemigoBiografia:
        "Es la suma de todos los proyectos que alguien empezó con entusiasmo y dejo a medias. Cada pieza suelta de su cuerpo fue la buena idea de alguien. Teme profundamente a quien termina lo que empieza.",
      nivelMontana: 3,
      mapaX: 48,
      mapaY: 62,
      intentos: [],
    },
    {
      id: 4,
      titulo: "Ahorrar para el viaje",
      descripcion: "Juntar lo necesario sin tocar el ahorro del semestre.",
      estado: "SUPERADO",
      categoriaCodigo: "ECONOMICAS",
      dificultadCodigo: "NORMAL",
      fechaLimite: dia(-11),
      fechaCreacion: instante(-60),
      nivelPreparacion: 94,
      enemigoNombre: "El Acreedor de Ahorrar para el viaje",
      enemigoBiografia:
        "Lleva un libro donde anota cada promesa que te hiciste y rompiste. Su cuerpo está hecho de monedas que nunca llegaron a su destino.",
      nivelMontana: 4,
      mapaX: 74,
      mapaY: 56,
      intentos: [
        {
          id: 1,
          numero: 1,
          resultado: "VICTORIA",
          fechaResolucion: instante(-11),
          nivelPreparacion: 94,
          nivelAvatar: 5,
          bonoItems: 14,
          etapasTotales: 5,
          etapasSuperadas: 5,
          detalleEtapas: "5 etapas superadas",
          explicacion:
            "Preparación 94/100, nivel del avatar 5 (+15), bono de clase +12, ítems equipados +14. Poder total 135 frente a un enemigo de dificultad Normal con poder 87.",
          experienciaOtorgada: 156,
          experienciaPerdida: 0,
          fragmentoDesbloqueado: "LORE_02",
          itemObtenido: "MARTILLO_TERMINAR",
        },
      ],
    },
    {
      id: 5,
      titulo: "Correr 10 km seguidos",
      descripcion: "Llegar a los 10 km sin parar a caminar.",
      estado: "FALLIDO",
      categoriaCodigo: "BLANDAS",
      dificultadCodigo: "DIFICIL",
      fechaLimite: dia(-4),
      fechaCreacion: instante(-45),
      nivelPreparacion: 37,
      enemigoNombre: "La Sombra de Correr 10 km seguidos",
      enemigoBiografia:
        "Tiene tu cara, tu voz y tus excusas. Es el único enemigo del mundo que conoce de antemano todos tus argumentos para no empezar hoy.",
      nivelMontana: 5,
      mapaX: 22,
      mapaY: 70,
      intentos: [
        {
          id: 2,
          numero: 1,
          resultado: "DERROTA",
          fechaResolucion: instante(-4),
          nivelPreparacion: 37,
          nivelAvatar: 6,
          bonoItems: 14,
          etapasTotales: 5,
          etapasSuperadas: 2,
          detalleEtapas: "2 de 5 etapas superadas",
          explicacion:
            "Preparación 37/100, nivel del avatar 6 (+18), bono de clase +12, ítems equipados +14. Poder total 81 frente a un enemigo de dificultad Difícil con poder 101.",
          experienciaOtorgada: 0,
          experienciaPerdida: 52,
          fragmentoDesbloqueado: null,
          itemObtenido: null,
        },
      ],
    },
  ];

  estado.tareas = [];
  crearTareas(1, PLANTILLAS.ESTUDIOS.slice(0, 2), -21, 9, 14, false);
  crearTareas(2, PLANTILLAS.IDIOMAS.slice(0, 2), -30, 0, 18, false);
  crearTareas(3, PLANTILLAS.PROYECTOS, -14, 2, 6, true);
  crearTareas(4, PLANTILLAS.ECONOMICAS.slice(0, 1), -60, -11, 40, true);
  crearTareas(5, PLANTILLAS.BLANDAS.slice(0, 1), -45, -4, 12, false);
}

sembrar();

// ---------------------------------------------------------------------------
// Derivaciones
// ---------------------------------------------------------------------------

const XP_BASE = 100;

function experienciaParaNivel(nivel: number): number {
  if (nivel <= 1) return 0;
  const n = nivel - 1;
  return (XP_BASE * n * (n + 1)) / 2;
}

function vistaAvatar(): Json {
  const clase = CLASES.find((c) => c.codigo === estado.avatar.claseCodigo) ?? CLASES[2];
  const piso = experienciaParaNivel(estado.avatar.nivel);
  const techo = experienciaParaNivel(estado.avatar.nivel + 1);
  return {
    ...estado.avatar,
    claseNombre: clase.nombre,
    claseIcono: clase.icono,
    estiloVisual: clase.estiloVisual,
    experienciaNivelActual: piso,
    experienciaSiguienteNivel: techo,
    porcentajeNivel: Math.round(((estado.avatar.experiencia - piso) / (techo - piso)) * 100),
    experienciaRestante: Math.max(0, techo - estado.avatar.experiencia),
  };
}

function tareasDe(objetivoId: number): TareaDemo[] {
  return estado.tareas.filter((t) => t.objetivoId === objetivoId);
}

function vistaTarea(tarea: TareaDemo): Json {
  const hoy = dia(0);
  const dentro = tarea.periodoInicio <= hoy && hoy <= tarea.periodoFin;
  return { ...tarea, dentroDePeriodo: dentro, esDeHoy: dentro && tarea.estado === "PENDIENTE" };
}

function resumenObjetivo(objetivo: ObjetivoDemo): Json {
  const categoria = CATEGORIAS.find((c) => c.codigo === objetivo.categoriaCodigo)!;
  const dificultad = DIFICULTADES.find((d) => d.codigo === objetivo.dificultadCodigo)!;
  const tareas = tareasDe(objetivo.id);
  const cumplidas = tareas.filter((t) => t.estado === "CUMPLIDA").length;
  const diasRestantes = Math.round(
    (new Date(objetivo.fechaLimite).getTime() - new Date(dia(0)).getTime()) / 86400000,
  );
  const etiquetas: Record<string, string> = {
    PREPARACION: "En preparación",
    MAZMORRA_DISPONIBLE: "Mazmorra disponible",
    SUPERADO: "Superado",
    FALLIDO: "Fallido",
  };
  return {
    id: objetivo.id,
    titulo: objetivo.titulo,
    descripcion: objetivo.descripcion,
    estado: objetivo.estado,
    estadoEtiqueta: etiquetas[objetivo.estado],
    categoriaCodigo: categoria.codigo,
    categoriaNombre: categoria.nombre,
    categoriaIcono: categoria.icono,
    categoriaColor: categoria.color,
    dificultadCodigo: dificultad.codigo,
    dificultadNombre: dificultad.nombre,
    dificultadColor: dificultad.color,
    fechaLimite: objetivo.fechaLimite,
    fechaCreacion: objetivo.fechaCreacion,
    diasRestantes,
    proximoAVencer: diasRestantes >= 0 && diasRestantes <= 3 && objetivo.estado === "PREPARACION",
    tareasTotales: tareas.length,
    tareasCumplidas: cumplidas,
    progreso: tareas.length === 0 ? 0 : Math.round((cumplidas / tareas.length) * 100),
    nivelPreparacion: Math.round(objetivo.nivelPreparacion),
    enemigoNombre: objetivo.enemigoNombre,
    ambienteMazmorra: categoria.ambienteMazmorra,
    nivelMontana: objetivo.nivelMontana,
    mapaX: objetivo.mapaX,
    mapaY: objetivo.mapaY,
  };
}

function detalleObjetivo(id: number): Json {
  const objetivo = estado.objetivos.find((o) => o.id === id)!;
  return {
    ...resumenObjetivo(objetivo),
    enemigoBiografia: objetivo.enemigoBiografia,
    tareas: tareasDe(id).map(vistaTarea),
    intentos: objetivo.intentos,
    numeroIntentos: objetivo.intentos.length,
  };
}

function estadisticas(): Json {
  const porCategoria: Record<string, number> = {};
  for (const objetivo of estado.objetivos) {
    porCategoria[objetivo.categoriaCodigo] = (porCategoria[objetivo.categoriaCodigo] ?? 0) + 1;
  }
  const superados = estado.objetivos.filter((o) => o.estado === "SUPERADO").length;
  const fallidos = estado.objetivos.filter((o) => o.estado === "FALLIDO").length;
  return {
    objetivosPropuestos: estado.objetivos.length,
    objetivosSuperados: superados,
    objetivosFallidos: fallidos,
    objetivosEnCurso: estado.objetivos.length - superados - fallidos,
    porcentajeCumplimiento:
      estado.objetivos.length === 0
        ? 0
        : Math.round((superados / estado.objetivos.length) * 100),
    tareasCumplidas: estado.tareas.filter((t) => t.estado === "CUMPLIDA").length,
    porCategoria,
  };
}

function logrosVista(): Json[] {
  return LOGROS.map((logro) => ({
    ...logro,
    desbloqueado: estado.logros.includes(logro.codigo),
    fechaDesbloqueo: estado.logros.includes(logro.codigo) ? instante(-7) : null,
  })).sort((a, b) => Number(b.desbloqueado) - Number(a.desbloqueado));
}

function inventarioVista(): Json[] {
  return estado.inventario.map((item) => ({
    ...item,
    ...ITEMS[item.codigo],
  }));
}

// ---------------------------------------------------------------------------
// Enrutador simulado
// ---------------------------------------------------------------------------

/** Resuelve una peticion contra el estado en memoria. */
export async function responderSimulado(
  metodo: string,
  ruta: string,
  cuerpo?: unknown,
): Promise<unknown> {
  // Latencia pequena para que las transiciones se sientan reales.
  await new Promise((resolver) => setTimeout(resolver, 110));

  const [camino, consulta] = ruta.split("?");
  const parametros = new URLSearchParams(consulta ?? "");
  const partes = camino.split("/").filter(Boolean);
  const datos = (cuerpo ?? {}) as Json;

  // --- Sesion -------------------------------------------------------------
  if (camino === "/usuarios/registro" || camino === "/usuarios/login") {
    if (typeof datos.nombre === "string" && datos.nombre.trim()) {
      estado.usuario.nombre = datos.nombre.trim();
      estado.avatar.nombre = datos.nombre.trim();
    }
    if (typeof datos.correo === "string") {
      estado.usuario.correo = datos.correo;
    }
    return {
      token: "demo",
      usuarioId: 1,
      nombre: estado.usuario.nombre,
      correo: estado.usuario.correo,
      avatarCreado: camino === "/usuarios/login",
    };
  }
  if (camino === "/usuarios/logout") return { mensaje: "Sesión cerrada." };
  if (camino === "/usuarios/recuperar-password") {
    return {
      mensaje: "Si el correo está registrado, recibirás un enlace válido por 30 minutos.",
      tokenDemostracion: "demo-token-prototipo",
    };
  }
  if (camino === "/usuarios/restablecer-password") {
    return { mensaje: "Tu contraseña fue actualizada." };
  }
  if (camino === "/usuarios/me") return { ...estado.usuario };
  if (camino === "/usuarios/me/preferencias") {
    Object.assign(estado.usuario, datos);
    if (datos.tema === "CLARO" || datos.tema === "OSCURO") {
      try {
        localStorage.setItem(CLAVE_TEMA_DEMO, datos.tema);
      } catch {
        // Si el navegador bloquea el almacenamiento, el tema dura esta sesión.
      }
    }
    return { ...estado.usuario };
  }
  if (camino.startsWith("/usuarios/") && camino.endsWith("/perfil")) {
    if (typeof datos.nombre === "string" && datos.nombre.trim()) {
      estado.usuario.nombre = datos.nombre.trim();
    }
    if (typeof datos.correo === "string" && datos.correo.trim()) {
      estado.usuario.correo = datos.correo.trim();
    }
    return { ...estado.usuario };
  }

  // --- Avatar -------------------------------------------------------------
  if (camino === "/avatares/opciones") {
    return {
      tonosPiel: ["claro", "medio", "trigueno", "oscuro", "ceniza"],
      coloresCabello: ["negro", "castano", "rubio", "rojo", "blanco", "azul"],
      coloresOjos: ["miel", "verde", "azul", "gris", "ambar"],
      rasgos: ["neutro", "cicatriz", "pecas", "barba", "antifaz"],
      clases: CLASES,
    };
  }
  if (camino === "/avatares/me" || camino === "/avatares") {
    if (metodo !== "GET") {
      Object.assign(estado.avatar, datos);
    }
    return vistaAvatar();
  }
  if (camino === "/avatares/me/historial") {
    return [
      { id: 1, avatarId: 1, nivel: 1, etapaVisual: 1, descripcion: "Llegaste a la orilla del mar de las cenizas.", fecha: instante(-38) },
      { id: 2, avatarId: 1, nivel: 3, etapaVisual: 2, descripcion: "Caminante", fecha: instante(-24) },
      { id: 3, avatarId: 1, nivel: 6, etapaVisual: 3, descripcion: "Escalador", fecha: instante(-1) },
    ];
  }

  // --- Catalogos ----------------------------------------------------------
  if (camino === "/catalogos") {
    return { clasesAvatar: CLASES, dificultades: DIFICULTADES, categorias: CATEGORIAS, items: Object.entries(ITEMS).map(([codigo, item]) => ({ codigo, ...item })), logros: LOGROS };
  }
  if (camino === "/catalogos/categorias") return CATEGORIAS;
  if (camino === "/catalogos/dificultades") return DIFICULTADES;
  if (camino === "/catalogos/clases") return CLASES;
  if (camino === "/catalogos/logros") return LOGROS;

  // --- Objetivos ----------------------------------------------------------
  if (camino === "/objetivos/sugerencias") {
    return PLANTILLAS[parametros.get("categoria") ?? "ESTUDIOS"] ?? [];
  }
  if (camino === "/objetivos/dificultad") {
    const tareas = (datos.tareas as Array<{ periodicidad?: string }>) ?? [];
    const categoria = CATEGORIAS.find((c) => c.codigo === datos.categoriaCodigo) ?? CATEGORIAS[0];
    const porSemana = tareas.reduce(
      (suma, tarea) =>
        suma + 7 / (tarea.periodicidad === "DIARIA" ? 1 : tarea.periodicidad === "MENSUAL" ? 30 : 7),
      0,
    );
    const dias = datos.fechaLimite
      ? Math.max(
          1,
          Math.round(
            (new Date(String(datos.fechaLimite)).getTime() - HOY.getTime()) / 86400000,
          ),
        )
      : 30;
    const puntaje =
      categoria.dificultadBase * 0.5 +
      Math.min(32, porSemana * 4.5) +
      Math.min(18, (dias / 14) * 3);
    const indice = Math.max(0, Math.min(4, Math.floor(puntaje / 20)));
    const nivel = DIFICULTADES[indice];
    return {
      codigo: nivel.codigo,
      nombre: nivel.nombre,
      color: nivel.color,
      multiplicador: nivel.multiplicadorExperiencia,
      explicacion: `Se calculo con la dificultad base de ${categoria.nombre}, la intensidad del plan de tareas y los ${dias} días disponibles hasta la fecha límite.`,
    };
  }
  if (camino === "/objetivos" && metodo === "GET") {
    const filtroEstado = parametros.get("estado");
    const filtroCategoria = parametros.get("categoria");
    return estado.objetivos
      .filter((o) => !filtroEstado || o.estado === filtroEstado)
      .filter((o) => !filtroCategoria || o.categoriaCodigo === filtroCategoria)
      .map(resumenObjetivo);
  }
  if (camino === "/objetivos" && metodo === "POST") {
    const categoria = CATEGORIAS.find((c) => c.codigo === datos.categoriaCodigo) ?? CATEGORIAS[0];
    const id = estado.siguienteId++;
    const nuevo: ObjetivoDemo = {
      id,
      titulo: String(datos.titulo ?? "Nueva misión"),
      descripcion: String(datos.descripcion ?? ""),
      estado: "PREPARACION",
      categoriaCodigo: categoria.codigo,
      dificultadCodigo: "NORMAL",
      fechaLimite: String(datos.fechaLimite ?? dia(14)),
      fechaCreacion: instante(0),
      nivelPreparacion: 0,
      enemigoNombre: `El Guardián de ${datos.titulo}`,
      enemigoBiografia: CATEGORIAS.find((c) => c.codigo === categoria.codigo)!.descripcion,
      nivelMontana: estado.objetivos.length + 1,
      mapaX: 30 + ((id * 17) % 50),
      mapaY: 28 + ((id * 23) % 44),
      intentos: [],
    };
    estado.objetivos.push(nuevo);
    const definiciones =
      (datos.tareas as Array<{ titulo: string; periodicidad: string; experienciaBase?: number }>) ?? [];
    crearTareas(
      id,
      definiciones.map((d) => ({
        titulo: d.titulo,
        periodicidad: d.periodicidad ?? "SEMANAL",
        experienciaBase: d.experienciaBase ?? 20,
      })),
      0,
      Math.max(
        1,
        Math.round(
          (new Date(nuevo.fechaLimite).getTime() - new Date(dia(0)).getTime()) / 86400000,
        ),
      ),
      0,
      categoria.requiereEvidencia,
    );
    return detalleObjetivo(id);
  }
  if (partes[0] === "objetivos" && partes.length === 2) {
    const id = Number(partes[1]);
    const objetivo = estado.objetivos.find((o) => o.id === id);
    if (!objetivo) throw new Error("El objetivo no existe");
    if (metodo === "PUT") {
      if (datos.titulo) objetivo.titulo = String(datos.titulo);
      if (datos.descripcion !== undefined) objetivo.descripcion = String(datos.descripcion);
      if (datos.fechaLimite) objetivo.fechaLimite = String(datos.fechaLimite);
    }
    if (metodo === "DELETE") {
      estado.objetivos = estado.objetivos.filter((o) => o.id !== id);
      return { mensaje: "El objetivo se elimino." };
    }
    return detalleObjetivo(id);
  }
  if (partes[0] === "objetivos" && partes[2] === "preparacion") {
    const objetivo = estado.objetivos.find((o) => o.id === Number(partes[1]))!;
    const tareas = tareasDe(objetivo.id);
    const cumplidas = tareas.filter((t) => t.estado === "CUMPLIDA").length;
    const dificultad = DIFICULTADES.find((d) => d.codigo === objetivo.dificultadCodigo)!;
    const base = dificultad.orden * 20;
    const porcentaje = tareas.length ? Math.round((cumplidas / tareas.length) * 100) : 0;
    const preparacion = Math.round(objetivo.nivelPreparacion);
    return {
      objetivoId: objetivo.id,
      estado: objetivo.estado,
      tareasTotales: tareas.length,
      tareasCumplidas: cumplidas,
      tareasIncumplidas: tareas.filter((t) => t.estado === "INCUMPLIDA").length,
      porcentajeCumplido: porcentaje,
      nivelPreparacion: preparacion,
      dificultadBase: base,
      dificultadEstimada: Math.max(5, base - Math.round(porcentaje / 2)),
      dificultadNombre: dificultad.nombre,
      diasRestantes: Math.round(
        (new Date(objetivo.fechaLimite).getTime() - new Date(dia(0)).getTime()) / 86400000,
      ),
      pronostico:
        preparacion >= 75
          ? "Vas bien encaminado. Con este nivel de preparación la mazmorra deberia caer sin sobresaltos."
          : preparacion >= 45
            ? "Vas a medio camino. Si mantienes el ritmo llegaras con margen."
            : "La preparación va corta. Necesitas apretar antes de la fecha límite.",
      explicacion:
        "La dificultad de la mazmorra depende de la dificultad base de la categoría, del porcentaje de tareas que cumplas antes de la fecha límite, del nivel de tu avatar y de los ítems que lleves equipados.",
    };
  }
  if (partes[0] === "objetivos" && partes[2] === "mazmorra" && partes.length === 3) {
    const objetivo = estado.objetivos.find((o) => o.id === Number(partes[1]))!;
    const categoria = CATEGORIAS.find((c) => c.codigo === objetivo.categoriaCodigo)!;
    const dias = Math.round(
      (new Date(objetivo.fechaLimite).getTime() - new Date(dia(0)).getTime()) / 86400000,
    );
    const habilitada = objetivo.estado === "MAZMORRA_DISPONIBLE";
    return {
      objetivoId: objetivo.id,
      estado: objetivo.estado,
      enemigoNombre: objetivo.enemigoNombre,
      enemigoBiografia: objetivo.enemigoBiografia,
      ambiente: categoria.ambienteMazmorra,
      nivelPreparacion: Math.round(objetivo.nivelPreparacion),
      diasRestantes: dias,
      habilitada,
      mensaje: habilitada
        ? `La puerta está abierta. ${objetivo.enemigoNombre} te espera al fondo de ${categoria.ambienteMazmorra}.`
        : objetivo.estado === "PREPARACION"
          ? `Todavía estas en fase de preparación. Faltan ${dias} días para la fecha límite.`
          : "Esta mazmorra ya fue resuelta.",
    };
  }
  if (partes[0] === "objetivos" && partes[3] === "enfrentar") {
    const objetivo = estado.objetivos.find((o) => o.id === Number(partes[1]))!;
    const dificultad = DIFICULTADES.find((d) => d.codigo === objetivo.dificultadCodigo)!;
    const clase = CLASES.find((c) => c.codigo === estado.avatar.claseCodigo)!;
    const bonoItems = estado.inventario
      .filter((i) => i.equipado)
      .reduce((suma, i) => suma + ITEMS[i.codigo].bonoMazmorra, 0);
    const poderJugador =
      Math.round(objetivo.nivelPreparacion) +
      clase.bonoPreparacion +
      bonoItems +
      estado.avatar.nivel * 3;
    const poderEnemigo = 45 + dificultad.orden * 14;

    const nombres = [
      `La entrada de ${objetivo.enemigoNombre.split(" de ")[0]}`,
      "El pasillo de las excusas",
      "La sala de lo que dejaste a medias",
      "El umbral del enemigo",
      "El enfrentamiento final",
    ];
    const narracionesExito = [
      "Entras firme. Las paredes se apartan lo justo.",
      "Reconoces cada excusa y sigues caminando.",
      "Lo inacabado te mira pasar sin poder detenerte.",
      `Cruzas el umbral. ${objetivo.enemigoNombre} por fin se pone de pie.`,
      "Tu último golpe cae donde tenía que caer.",
    ];
    const narracionesFallo = [
      "No pasas de la entrada. El suelo no te reconoce el paso.",
      "Las excusas tienen tu voz y esta vez te convencen.",
      "Lo que dejaste a medias te sujeta por los tobillos.",
      `Llegas al umbral sin aire. ${objetivo.enemigoNombre} ni se levanta.`,
      `${objetivo.enemigoNombre} te derriba en el último tramo.`,
    ];

    const etapas: Json[] = [];
    let superadas = 0;
    for (let i = 1; i <= 5; i++) {
      const exigencia = Math.round(poderEnemigo * (0.45 + 0.16 * (i - 1)));
      const superada = poderJugador >= exigencia;
      if (superada) superadas++;
      etapas.push({
        numero: i,
        nombre: nombres[i - 1],
        exigencia,
        poderJugador,
        superada,
        narracion: superada ? narracionesExito[i - 1] : narracionesFallo[i - 1],
      });
      if (!superada) break;
    }

    const victoria = superadas === 5;
    const experiencia = victoria ? Math.round(120 * dificultad.multiplicadorExperiencia) : 0;
    const perdida = victoria ? 0 : Math.min(80, 20 + dificultad.orden * 8);

    objetivo.estado = victoria ? "SUPERADO" : "FALLIDO";
    estado.avatar.experiencia = Math.max(0, estado.avatar.experiencia + experiencia - perdida);
    while (estado.avatar.experiencia >= experienciaParaNivel(estado.avatar.nivel + 1)) {
      estado.avatar.nivel++;
    }

    let fragmento: string | null = null;
    if (victoria) {
      const siguiente = LORE.find((l) => !estado.fragmentos.includes(l.codigo));
      if (siguiente) {
        estado.fragmentos.push(siguiente.codigo);
        fragmento = siguiente.codigo;
      }
      if (!estado.inventario.some((i) => i.codigo === "CORONA_CUMBRE") && dificultad.orden >= 5) {
        estado.inventario.push({ id: estado.siguienteId++, codigo: "CORONA_CUMBRE", cantidad: 1, equipado: false, origen: "MAZMORRA", detalleOrigen: `Victoria sobre ${objetivo.enemigoNombre}`, fechaObtencion: instante(0) });
      }
    }

    objetivo.intentos.push({
      id: estado.siguienteId++,
      numero: objetivo.intentos.length + 1,
      resultado: victoria ? "VICTORIA" : "DERROTA",
      fechaResolucion: instante(0),
      nivelPreparacion: objetivo.nivelPreparacion,
      nivelAvatar: estado.avatar.nivel,
      bonoItems,
      etapasTotales: 5,
      etapasSuperadas: superadas,
      detalleEtapas: `${superadas} de 5 etapas superadas`,
      explicacion: "",
      experienciaOtorgada: experiencia,
      experienciaPerdida: perdida,
      fragmentoDesbloqueado: fragmento,
      itemObtenido: null,
    });

    return {
      resultado: victoria ? "VICTORIA" : "DERROTA",
      etapas,
      etapasSuperadas: superadas,
      etapasTotales: 5,
      poderJugador,
      poderEnemigo,
      explicacion: `Preparacion ${Math.round(objetivo.nivelPreparacion)}/100, nivel del avatar ${estado.avatar.nivel} (+${estado.avatar.nivel * 3}), bono de clase +${clase.bonoPreparacion}, ítems equipados +${bonoItems}. Poder total ${poderJugador} frente a un enemigo de dificultad ${dificultad.nombre} con poder ${poderEnemigo}.`,
      narracion: victoria
        ? `${objetivo.enemigoNombre} se deshace en ceniza y el aire se queda quieto. Lo que viniste a hacer, lo hiciste.`
        : `Caes en la etapa ${superadas + 1}. ${objetivo.enemigoNombre} no celebra: solo vuelve a su sitio, como si siempre hubiera sabido que ibas a volver. Las tareas que si cumpliste siguen contando.`,
      entrega: {
        experiencia,
        nivelAnterior: estado.avatar.nivel,
        nivelNuevo: estado.avatar.nivel,
        subioNivel: false,
        evoluciono: false,
        etapaVisual: estado.avatar.etapaVisual,
        itemsEntregados: victoria && dificultad.orden >= 5 ? ["CORONA_CUMBRE"] : [],
        logrosDesbloqueados: [],
        mensaje: victoria ? `Ganaste ${experiencia} de experiencia.` : "No hubo recompensa en este intento.",
      },
      experienciaPerdida: perdida,
      fragmentoDesbloqueado: fragmento,
      puedeReintentar: !victoria,
    };
  }
  if (partes[0] === "objetivos" && partes[2] === "reintento") {
    const objetivo = estado.objetivos.find((o) => o.id === Number(partes[1]))!;
    objetivo.estado = "PREPARACION";
    objetivo.fechaLimite = String(datos.fechaLimite);
    return {
      objetivoId: objetivo.id,
      estado: objetivo.estado,
      fechaLimite: objetivo.fechaLimite,
      intentosAnteriores: objetivo.intentos.length,
      tareasRegeneradas: 0,
      nivelPreparacion: Math.round(objetivo.nivelPreparacion),
      mensaje: "Nuevo ciclo de preparación abierto.",
    };
  }
  if (partes[0] === "objetivos" && partes[2] === "tareas") {
    const objetivoId = Number(partes[1]);
    if (metodo === "DELETE") {
      estado.tareas = estado.tareas.filter((t) => t.id !== Number(partes[3]));
      return { mensaje: "Tarea eliminada." };
    }
    const objetivo = estado.objetivos.find((o) => o.id === objetivoId)!;
    crearTareas(
      objetivoId,
      [
        {
          titulo: String(datos.titulo),
          periodicidad: String(datos.periodicidad ?? "SEMANAL"),
          experienciaBase: 20,
        },
      ],
      0,
      Math.max(
        1,
        Math.round(
          (new Date(objetivo.fechaLimite).getTime() - new Date(dia(0)).getTime()) / 86400000,
        ),
      ),
      0,
      false,
    );
    return tareasDe(objetivoId).map(vistaTarea);
  }

  // --- Tareas -------------------------------------------------------------
  if (partes[0] === "tareas" && partes[2] === "requisitos") {
    const tarea = estado.tareas.find((t) => t.id === Number(partes[1]))!;
    return {
      tareaId: tarea.id,
      titulo: tarea.titulo,
      requisitos: [
        `Registrar el cumplimiento dentro del periodo válido: del ${tarea.periodoInicio} al ${tarea.periodoFin}.`,
        "Confirmar de forma explicita que la tarea quedó hecha.",
        tarea.requiereEvidencia
          ? "Adjuntar una nota corta describiendo qué hiciste (obligatorio en esta categoría)."
          : "Puedes agregar una nota de respaldo, aunque no es obligatoria.",
        "Dejar al menos 2 minutos entre un registro y el siguiente del mismo objetivo.",
      ],
      requiereEvidencia: tarea.requiereEvidencia,
      dentroDePeriodo: tarea.periodoInicio <= dia(0) && dia(0) <= tarea.periodoFin,
      ventanaHoras: 36,
      experiencia: tarea.experienciaBase,
      advertencia:
        "Si el sistema detecta un patron sospechoso no te castiga de inmediato: te avisa y te deja revisar tu registro antes de aplicar cualquier consecuencia.",
    };
  }
  if (partes[0] === "tareas" && partes[2] === "completar") {
    const tarea = estado.tareas.find((t) => t.id === Number(partes[1]))!;
    tarea.estado = "CUMPLIDA";
    tarea.fechaCumplimiento = instante(0);
    tarea.evidencia = (datos.evidencia as string) ?? null;

    const objetivo = estado.objetivos.find((o) => o.id === tarea.objetivoId)!;
    const total = Math.max(1, tareasDe(objetivo.id).length);
    objetivo.nivelPreparacion = Math.min(100, objetivo.nivelPreparacion + 100 / total);

    const dificultad = DIFICULTADES.find((d) => d.codigo === objetivo.dificultadCodigo)!;
    const experiencia = Math.round(tarea.experienciaBase * dificultad.multiplicadorExperiencia);
    const nivelAnterior = estado.avatar.nivel;
    estado.avatar.experiencia += experiencia;
    while (estado.avatar.experiencia >= experienciaParaNivel(estado.avatar.nivel + 1)) {
      estado.avatar.nivel++;
    }
    const subioNivel = estado.avatar.nivel > nivelAnterior;
    if (subioNivel && estado.avatar.nivel >= 10) estado.avatar.etapaVisual = 4;

    const cumplidas = tareasDe(objetivo.id).filter((t) => t.estado === "CUMPLIDA").length;
    return {
      entrega: {
        experiencia,
        nivelAnterior,
        nivelNuevo: estado.avatar.nivel,
        subioNivel,
        evoluciono: subioNivel && estado.avatar.nivel >= 10,
        etapaVisual: estado.avatar.etapaVisual,
        itemsEntregados: cumplidas % 5 === 0 ? ["CUERDA_HABITO"] : [],
        logrosDesbloqueados: [],
        mensaje: `Ganaste ${experiencia} de experiencia.`,
      },
      nivelPreparacion: Math.round(objetivo.nivelPreparacion),
      progreso: Math.round((cumplidas / total) * 100),
      sospechaId: null,
      avisoSospecha: null,
      penalizacionLevantada: false,
      mensaje: `Ganaste ${experiencia} de experiencia.`,
    };
  }

  // --- Progreso -----------------------------------------------------------
  if (camino === "/dashboard") {
    const activos = estado.objetivos.filter(
      (o) => o.estado === "PREPARACION" || o.estado === "MAZMORRA_DISPONIBLE",
    );
    const tareasHoy = estado.tareas
      .filter((t) => {
        const objetivo = estado.objetivos.find((o) => o.id === t.objetivoId);
        return (
          objetivo?.estado === "PREPARACION" &&
          t.estado === "PENDIENTE" &&
          t.periodoInicio <= dia(0) &&
          dia(0) <= t.periodoFin
        );
      })
      .map((t) => ({
        ...vistaTarea(t),
        objetivoId: t.objetivoId,
        objetivoTitulo: estado.objetivos.find((o) => o.id === t.objetivoId)?.titulo,
      }));

    return {
      avatar: vistaAvatar(),
      objetivosActivos: activos.map(resumenObjetivo),
      tareasDeHoy: tareasHoy,
      mazmorrasDisponibles: estado.objetivos
        .filter((o) => o.estado === "MAZMORRA_DISPONIBLE")
        .map(resumenObjetivo),
      proximosAVencer: activos
        .filter((o) => o.estado === "PREPARACION")
        .map(resumenObjetivo)
        .filter((o) => (o.proximoAVencer as boolean)),
      ultimosLogros: logrosVista().slice(0, 4),
      racha: 5,
      tareasCumplidasTotales: estado.tareas.filter((t) => t.estado === "CUMPLIDA").length,
      notificacionesSinLeer: estado.notificaciones.filter((n) => !n.leida).length,
      estadisticas: estadisticas(),
    };
  }
  if (camino === "/estadisticas") return estadisticas();
  if (camino === "/inventario") return inventarioVista();
  if (partes[0] === "inventario" && partes[2] === "equipar") {
    const item = estado.inventario.find((i) => i.id === Number(partes[1]));
    if (item) item.equipado = !item.equipado;
    return {
      id: item?.id,
      equipado: item?.equipado,
      bonoEquipoTotal: estado.inventario
        .filter((i) => i.equipado)
        .reduce((suma, i) => suma + ITEMS[i.codigo].bonoMazmorra, 0),
    };
  }
  if (camino === "/logros") return logrosVista();
  if (camino === "/linea-tiempo") {
    const eventos: Json[] = [];
    for (const objetivo of estado.objetivos) {
      for (const intento of objetivo.intentos as Array<Json>) {
        eventos.push({
          tipo: intento.resultado === "VICTORIA" ? "VICTORIA" : "DERROTA",
          fecha: intento.fechaResolucion,
          titulo:
            intento.resultado === "VICTORIA"
              ? `Venciste a ${objetivo.enemigoNombre}`
              : `Caiste ante ${objetivo.enemigoNombre}`,
          detalle: `${objetivo.titulo} - intento ${intento.numero}, ${intento.etapasSuperadas}/5 etapas superadas.`,
          icono: intento.resultado === "VICTORIA" ? "V" : "x",
        });
      }
      eventos.push({
        tipo: "OBJETIVO_CREADO",
        fecha: objetivo.fechaCreacion,
        titulo: `Registraste ${objetivo.titulo}`,
        detalle: `Nacio ${objetivo.enemigoNombre}.`,
        icono: "+",
      });
    }
    for (const logro of logrosVista()) {
      if (logro.desbloqueado) {
        eventos.push({
          tipo: "LOGRO",
          fecha: logro.fechaDesbloqueo,
          titulo: `Logro: ${logro.nombre}`,
          detalle: logro.descripcion,
          icono: logro.icono,
        });
      }
    }
    return eventos.sort((a, b) => String(b.fecha).localeCompare(String(a.fecha)));
  }

  // --- Narrativa ----------------------------------------------------------
  if (camino === "/narrativa/historia") {
    return LORE.map((fragmento) => {
      const abierto = estado.fragmentos.includes(fragmento.codigo);
      return {
        codigo: fragmento.codigo,
        orden: fragmento.orden,
        nivelMontana: fragmento.nivelMontana,
        desbloqueado: abierto,
        titulo: abierto ? fragmento.titulo : "Fragmento sellado",
        cuerpo: abierto
          ? fragmento.cuerpo
          : "Este fragmento se revelara cuando superes una mazmorra más.",
      };
    });
  }
  if (camino === "/narrativa/montana") {
    return {
      niveles: estado.objetivos.map((objetivo) => ({
        objetivoId: objetivo.id,
        nivelMontana: objetivo.nivelMontana,
        titulo: objetivo.titulo,
        enemigo: objetivo.enemigoNombre,
        ambiente: CATEGORIAS.find((c) => c.codigo === objetivo.categoriaCodigo)!.ambienteMazmorra,
        estado: objetivo.estado,
        superado: objetivo.estado === "SUPERADO",
        enCurso: objetivo.estado === "PREPARACION" || objetivo.estado === "MAZMORRA_DISPONIBLE",
        fallido: objetivo.estado === "FALLIDO",
        nivelPreparacion: Math.round(objetivo.nivelPreparacion),
      })),
      alturaAlcanzada: estado.objetivos.filter((o) => o.estado === "SUPERADO").length,
      totalNiveles: estado.objetivos.length,
      fragmentosRevelados: estado.fragmentos.length,
      fragmentosTotales: LORE.length,
    };
  }
  if (camino === "/narrativa/mapa") {
    return estado.objetivos
      .filter((o) => o.estado !== "SUPERADO")
      .map((objetivo) => ({
        objetivoId: objetivo.id,
        titulo: objetivo.titulo,
        enemigo: objetivo.enemigoNombre,
        ambiente: CATEGORIAS.find((c) => c.codigo === objetivo.categoriaCodigo)!.ambienteMazmorra,
        estado: objetivo.estado,
        categoriaCodigo: objetivo.categoriaCodigo,
        x: objetivo.mapaX,
        y: objetivo.mapaY,
      }));
  }

  // --- Refugio ------------------------------------------------------------
  if (camino === "/refugio") {
    return {
      disponible: true,
      mensaje: "El fuego esta encendido. Hay gente dentro que subió antes que tu.",
      animo: "BUEN_AVANCE",
      racha: 5,
      objetivosEnPreparacion: estado.objetivos.filter((o) => o.estado === "PREPARACION").length,
      personajes: PERSONAJES,
    };
  }
  if (camino === "/refugio/caidos") return CAIDOS;
  if (partes[0] === "refugio" && partes[3] === "conversar") {
    const codigo = partes[2];
    const personaje = PERSONAJES.find((p) => p.codigo === codigo)!;
    const textos = DIALOGOS[codigo] ?? ["El personaje te mira y asiente en silencio."];
    const entrego = personaje.cumpleCondicion && personaje.diasParaProximaEntrega === 0;
    if (entrego && personaje.itemEntrega) {
      const existente = estado.inventario.find((i) => i.codigo === personaje.itemEntrega);
      if (existente) {
        existente.cantidad++;
      } else {
        estado.inventario.push({
          id: estado.siguienteId++,
          codigo: personaje.itemEntrega,
          cantidad: 1,
          equipado: false,
          origen: "REFUGIO",
          detalleOrigen: `Entregado por ${personaje.nombre}`,
          fechaObtencion: instante(0),
        });
      }
    }
    return {
      personaje: personaje.nombre,
      sprite: personaje.sprite,
      animo: "BUEN_AVANCE",
      dialogo: textos[Math.floor(Math.random() * textos.length)],
      retroalimentacion: "Tu preparación de 'Aprobar calculo diferencial' va en 68/100.",
      racha: 5,
      entrega: {
        entregado: entrego,
        itemCodigo: entrego ? personaje.itemEntrega : undefined,
        motivo: entrego
          ? `${personaje.nombre} te entrega algo que ya no necesita.`
          : personaje.diasParaProximaEntrega > 0
            ? `Ya recibiste el ítem máximo permitido en el periodo. Podrás recibir el siguiente en ${personaje.diasParaProximaEntrega} dias.`
            : `Necesitas una racha de ${personaje.rachaRequerida} tareas cumplidas. Llevas 5.`,
      },
    };
  }

  // --- Eventos ------------------------------------------------------------
  if (camino === "/eventos/pendiente") {
    return estado.eventoPendiente
      ? { hayEvento: true, evento: estado.eventoPendiente }
      : { hayEvento: false };
  }
  if (partes[0] === "eventos" && partes[2] === "responder") {
    const participa = Boolean(datos.participa);
    const pendiente = estado.eventoPendiente;
    if (pendiente) {
      const resultado = participa
        ? "Obtuviste 35 de experiencia extra."
        : "Rodeaste el evento. No se aplico ninguna penalización.";
      if (participa) estado.avatar.experiencia += 35;
      estado.eventos.unshift({
        ...pendiente,
        estado: participa ? "ACEPTADO" : "RECHAZADO",
        fechaRespuesta: instante(0),
        resultado,
      });
      estado.eventoPendiente = null;
      return { participo: participa, resultado, mensaje: resultado };
    }
    return { mensaje: "No hay eventos pendientes." };
  }
  if (camino === "/eventos/historial") {
    return estado.eventos.map((evento) => {
      const definicion = {
        VIENTO_CENIZA: { nombre: "Viento de ceniza", descripcion: "Un viento sube de la orilla y te empuja ladera arriba.", sprite: "~", tipoEfecto: "BONO_EXPERIENCIA" },
        MERCADER_NIEBLA: { nombre: "El mercader de la niebla", descripcion: "Aparece una figura con un fardo a la espalda.", sprite: "?", tipoEfecto: "ENTREGA_ITEM" },
        GRIETA_DUDA: { nombre: "La grieta de la duda", descripcion: "El camino se abre y escuchas tu propia voz diciendote que no vas a lograrlo.", sprite: "!", tipoEfecto: "RETO_TEMPORAL" },
        ECO_CUMBRE: { nombre: "Eco de la cumbre", descripcion: "Un sonido baja desde arriba y sientes que alguien lleva la cuenta de tu esfuerzo.", sprite: "^", tipoEfecto: "BONO_EXPERIENCIA" },
        HOGUERA_AJENA: { nombre: "Hoguera ajena", descripcion: "Encuentras los restos tibios de la hoguera de alguien que subió antes.", sprite: "o", tipoEfecto: "ENTREGA_ITEM" },
      }[String(evento.codigo)] ?? { nombre: String(evento.codigo), descripcion: "", sprite: "?", tipoEfecto: null };
      return { ...evento, ...definicion };
    });
  }

  // --- Honestidad ---------------------------------------------------------
  if (camino === "/honestidad/sospechas" || camino === "/honestidad/sospechas/pendientes") {
    return camino.endsWith("pendientes")
      ? estado.sospechas.filter(
          (s) => s.estado === "REGISTRADA" || s.estado === "EN_REVISION",
        )
      : estado.sospechas;
  }
  if (partes[0] === "honestidad" && partes[3] === "revisar") {
    const sospecha = estado.sospechas.find((s) => s.id === Number(partes[2]));
    const reconoce = Boolean(datos.reconoce);
    if (sospecha) {
      sospecha.estado = reconoce ? "CONFIRMADA" : "DESCARTADA";
      sospecha.experienciaRevertida = reconoce ? 38 : 0;
    }
    if (reconoce) {
      estado.avatar.experiencia = Math.max(0, estado.avatar.experiencia - 38);
      estado.usuario.penalizado = true;
      estado.usuario.tareasParaRedencion = 3;
      return {
        resultado: "CONFIRMADA",
        causa: "Reconociste que el registro no era real.",
        experienciaRevertida: 38,
        tareasParaRedencion: 3,
        escena:
          "El Que Cuenta los Días levanta la vista de su libro y, por primera vez, encuentra un número que no cuadra. No grita. Solo tacha la linea de más y sigue contando. Sobre la ladera queda una marca tibia que se borrara sola cuando vuelvas a cumplir de verdad.",
        mensaje: "El castigo es proporcional y recuperable: lo que cumpliste de verdad no se borro.",
      };
    }
    return {
      resultado: "DESCARTADA",
      mensaje:
        "Gracias por confirmar. No se aplico ninguna consecuencia y tu registro se mantiene tal como lo dejaste.",
    };
  }

  // --- Notificaciones -----------------------------------------------------
  if (camino === "/notificaciones") return estado.notificaciones;
  if (camino === "/notificaciones/leidas") {
    estado.notificaciones.forEach((n) => (n.leida = true));
    return { marcadas: estado.notificaciones.length };
  }
  if (partes[0] === "notificaciones" && partes[2] === "leida") {
    const notificacion = estado.notificaciones.find((n) => n.id === Number(partes[1]));
    if (notificacion) notificacion.leida = true;
    return { sinLeer: estado.notificaciones.filter((n) => !n.leida).length };
  }

  throw new Error(`El prototipo no simula la ruta ${metodo} ${ruta}`);
}
