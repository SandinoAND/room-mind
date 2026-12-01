/** Tipos que refleja la API de Room Mind. */

export type EstadoObjetivo =
  | "PREPARACION"
  | "MAZMORRA_DISPONIBLE"
  | "SUPERADO"
  | "FALLIDO";

export type Periodicidad = "DIARIA" | "SEMANAL" | "MENSUAL";

export type EstadoTarea = "PENDIENTE" | "CUMPLIDA" | "INCUMPLIDA";

export type EstadoSospecha =
  | "REGISTRADA"
  | "EN_REVISION"
  | "CONFIRMADA"
  | "DESCARTADA";

export type Tema = "OSCURO" | "CLARO";

export interface Sesion {
  token: string;
  usuarioId: number;
  nombre: string;
  correo: string;
  avatarCreado: boolean;
}

export interface Usuario {
  id: number;
  nombre: string;
  correo: string;
  foto: string | null;
  fechaRegistro: string;
  tema: Tema;
  sonidoActivo: boolean;
  notificarMisiones: boolean;
  notificarLogros: boolean;
  notificarRecordatorios: boolean;
  antelacionRecordatorioHoras: number;
  penalizado: boolean;
  tareasParaRedencion: number;
}

export interface Avatar {
  id: number;
  nombre: string;
  claseCodigo: string;
  claseNombre: string;
  claseIcono: string;
  estiloVisual: string;
  nivel: number;
  experiencia: number;
  experienciaNivelActual: number;
  experienciaSiguienteNivel: number;
  porcentajeNivel: number;
  experienciaRestante: number;
  etapaVisual: number;
  tonoPiel: string;
  colorCabello: string;
  colorOjos: string;
  rasgo: string;
  fechaCreacion: string;
}

export interface ClaseAvatar {
  codigo: string;
  nombre: string;
  descripcion: string;
  bonoPreparacion: number;
  estiloVisual: string;
  icono: string;
}

export interface OpcionesAvatar {
  tonosPiel: string[];
  coloresCabello: string[];
  coloresOjos: string[];
  rasgos: string[];
  clases: ClaseAvatar[];
}

export interface Categoria {
  codigo: string;
  nombre: string;
  descripcion: string;
  dificultadBase: number;
  ambienteMazmorra: string;
  icono: string;
  color: string;
  ventanaCumplimientoHoras: number;
  requiereEvidencia: boolean;
}

export interface Dificultad {
  codigo: string;
  nombre: string;
  multiplicadorExperiencia: number;
  orden: number;
  icono: string;
  color: string;
}

export interface Catalogos {
  clasesAvatar: ClaseAvatar[];
  dificultades: Dificultad[];
  categorias: Categoria[];
  items: ItemCatalogo[];
  logros: LogroCatalogo[];
}

export interface ItemCatalogo {
  codigo: string;
  nombre: string;
  descripcion: string;
  tipo: string;
  rareza: string;
  icono: string;
  bonoMazmorra: number;
}

export interface LogroCatalogo {
  codigo: string;
  nombre: string;
  descripcion: string;
  icono: string;
  condicion: string;
  valorRequerido: number;
}

export interface ResumenObjetivo {
  id: number;
  titulo: string;
  descripcion: string;
  estado: EstadoObjetivo;
  estadoEtiqueta: string;
  categoriaCodigo: string;
  categoriaNombre: string;
  categoriaIcono: string;
  categoriaColor: string;
  dificultadCodigo: string;
  dificultadNombre: string;
  dificultadColor: string;
  fechaLimite: string;
  fechaCreacion: string;
  diasRestantes: number;
  proximoAVencer: boolean;
  tareasTotales: number;
  tareasCumplidas: number;
  progreso: number;
  nivelPreparacion: number;
  enemigoNombre: string;
  ambienteMazmorra: string;
  nivelMontana: number;
  mapaX: number;
  mapaY: number;
}

export interface Tarea {
  id: number;
  titulo: string;
  periodicidad: Periodicidad;
  estado: EstadoTarea;
  periodoInicio: string;
  periodoFin: string;
  experienciaBase: number;
  fechaCumplimiento: string | null;
  evidencia: string | null;
  imagenEvidencia?: string | null;
  requiereEvidencia: boolean;
  secuencia: number;
  dentroDePeriodo: boolean;
  esDeHoy: boolean;
  objetivoId?: number;
  objetivoTitulo?: string;
}

export interface IntentoMazmorra {
  id: number;
  numero: number;
  resultado: "VICTORIA" | "DERROTA";
  fechaResolucion: string;
  nivelPreparacion: number;
  nivelAvatar: number;
  bonoItems: number;
  etapasTotales: number;
  etapasSuperadas: number;
  detalleEtapas: string;
  explicacion: string;
  experienciaOtorgada: number;
  experienciaPerdida: number;
  fragmentoDesbloqueado: string | null;
  itemObtenido: string | null;
}

export interface DetalleObjetivo extends Omit<ResumenObjetivo, "intentos"> {
  enemigoBiografia: string;
  tareas: Tarea[];
  intentos: IntentoMazmorra[];
  numeroIntentos: number;
}

export interface Preparacion {
  objetivoId: number;
  estado: EstadoObjetivo;
  tareasTotales: number;
  tareasCumplidas: number;
  tareasIncumplidas: number;
  porcentajeCumplido: number;
  nivelPreparacion: number;
  dificultadBase: number;
  dificultadEstimada: number;
  dificultadNombre: string;
  diasRestantes: number;
  pronostico: string;
  explicacion: string;
}

export interface Entrega {
  experiencia: number;
  nivelAnterior: number;
  nivelNuevo: number;
  subioNivel: boolean;
  evoluciono: boolean;
  etapaVisual: number;
  itemsEntregados: string[];
  logrosDesbloqueados: string[];
  mensaje: string;
}

export interface ResultadoCumplimiento {
  entrega: Entrega;
  nivelPreparacion: number;
  progreso: number;
  sospechaId: number | null;
  avisoSospecha: string | null;
  penalizacionLevantada: boolean;
  mensaje: string;
}

export interface EtapaMazmorra {
  numero: number;
  nombre: string;
  exigencia: number;
  poderJugador: number;
  superada: boolean;
  narracion: string;
}

export interface ResultadoMazmorra {
  resultado: "VICTORIA" | "DERROTA";
  etapas: EtapaMazmorra[];
  etapasSuperadas: number;
  etapasTotales: number;
  poderJugador: number;
  poderEnemigo: number;
  explicacion: string;
  narracion: string;
  entrega: Entrega;
  experienciaPerdida: number;
  fragmentoDesbloqueado: string | null;
  puedeReintentar: boolean;
}

export interface PuertaMazmorra {
  objetivoId: number;
  estado: EstadoObjetivo;
  enemigoNombre: string;
  enemigoBiografia: string;
  ambiente: string;
  nivelPreparacion: number;
  diasRestantes: number;
  habilitada: boolean;
  mensaje: string;
}

export interface Dashboard {
  avatar: Avatar;
  objetivosActivos: ResumenObjetivo[];
  tareasDeHoy: Tarea[];
  mazmorrasDisponibles: ResumenObjetivo[];
  proximosAVencer: ResumenObjetivo[];
  ultimosLogros: Logro[];
  racha: number;
  tareasCumplidasTotales: number;
  notificacionesSinLeer: number;
  estadisticas: Estadisticas;
}

export interface Estadisticas {
  objetivosPropuestos: number;
  objetivosSuperados: number;
  objetivosFallidos: number;
  objetivosEnCurso: number;
  porcentajeCumplimiento: number;
  tareasCumplidas: number;
  porCategoria: Record<string, number>;
}

export interface Logro {
  codigo: string;
  nombre: string;
  descripcion: string;
  icono: string;
  condicion: string;
  valorRequerido: number;
  desbloqueado: boolean;
  fechaDesbloqueo: string | null;
}

export interface ItemInventario {
  id: number;
  codigo: string;
  nombre: string;
  descripcion: string;
  tipo: string;
  rareza: string;
  icono: string;
  bonoMazmorra: number;
  cantidad: number;
  equipado: boolean;
  origen: string;
  detalleOrigen: string;
  fechaObtencion: string;
}

export interface EventoLineaTiempo {
  tipo: string;
  fecha: string;
  titulo: string;
  detalle: string;
  icono: string;
}

export interface Fragmento {
  codigo: string;
  orden: number;
  nivelMontana: number;
  desbloqueado: boolean;
  titulo: string;
  cuerpo: string;
}

export interface NivelMontana {
  objetivoId: number;
  nivelMontana: number;
  titulo: string;
  enemigo: string;
  ambiente: string;
  estado: EstadoObjetivo;
  superado: boolean;
  enCurso: boolean;
  fallido: boolean;
  nivelPreparacion: number;
}

export interface Montana {
  niveles: NivelMontana[];
  alturaAlcanzada: number;
  totalNiveles: number;
  fragmentosRevelados: number;
  fragmentosTotales: number;
}

export interface PuntoMapa {
  objetivoId: number;
  titulo: string;
  enemigo: string;
  ambiente: string;
  estado: EstadoObjetivo;
  categoriaCodigo: string;
  x: number;
  y: number;
}

export interface PersonajeRefugio {
  codigo: string;
  nombre: string;
  rol: string;
  descripcion: string;
  sprite: string;
  rachaRequerida: number;
  itemEntrega: string | null;
  cumpleCondicion: boolean;
  diasParaProximaEntrega: number;
}

export interface Refugio {
  disponible: boolean;
  mensaje: string;
  animo: string;
  racha: number;
  objetivosEnPreparacion: number;
  personajes: PersonajeRefugio[];
}

export interface Conversacion {
  personaje: string;
  sprite: string;
  animo: string;
  dialogo: string;
  retroalimentacion: string | null;
  racha: number;
  entrega: {
    entregado: boolean;
    itemCodigo?: string;
    motivo: string;
  };
}

export interface Caido {
  codigo: string;
  nombre: string;
  historia: string;
  motivoCaida: string;
  sprite: string;
  nivelMontana: number;
}

export interface Sospecha {
  id: number;
  regla: string;
  motivo: string;
  evidencia: string;
  estado: EstadoSospecha;
  fechaDeteccion: string;
  fechaLimiteRespuesta: string;
  horasParaResponder: number;
  experienciaRevertida: number;
  objetivoId: number;
  tareaId: number;
  aviso: string;
}

export interface ResultadoRevision {
  resultado: "CONFIRMADA" | "DESCARTADA";
  mensaje: string;
  causa?: string;
  experienciaRevertida?: number;
  tareasParaRedencion?: number;
  escena?: string;
}

export interface EventoEspecial {
  id: number;
  codigo: string;
  nombre: string;
  descripcion: string;
  sprite: string;
  tipoEfecto: string | null;
  estado: "PENDIENTE" | "ACEPTADO" | "RECHAZADO";
  fechaAparicion: string;
  fechaRespuesta: string | null;
  resultado: string | null;
  objetivoId: number | null;
}

export interface Notificacion {
  id: number;
  tipo: string;
  titulo: string;
  mensaje: string;
  icono: string;
  leida: boolean;
  fecha: string;
}

export interface RequisitosTarea {
  tareaId: number;
  titulo: string;
  requisitos: string[];
  requiereEvidencia: boolean;
  dentroDePeriodo: boolean;
  ventanaHoras: number;
  experiencia: number;
  advertencia: string;
}

export interface DificultadPrevista {
  codigo: string;
  nombre: string;
  color: string;
  multiplicador: number;
  explicacion: string;
}

export interface SugerenciaTarea {
  titulo: string;
  periodicidad: Periodicidad;
  experienciaBase: number;
}

export interface HistorialAvatar {
  id: number;
  avatarId: number;
  nivel: number;
  etapaVisual: number;
  descripcion: string;
  fecha: string;
}
