/**
 * Cliente HTTP de Room Mind.
 *
 * Centraliza la URL base, el token de sesion y la traduccion de errores de la
 * API a mensajes que el jugador pueda leer.
 */

const BASE = import.meta.env.VITE_API_URL ?? "http://localhost:8080/api";

const CLAVE_TOKEN = "roommind.token";

export function guardarToken(token: string | null): void {
  if (token) {
    localStorage.setItem(CLAVE_TOKEN, token);
  } else {
    localStorage.removeItem(CLAVE_TOKEN);
  }
}

export function leerToken(): string | null {
  try {
    return localStorage.getItem(CLAVE_TOKEN);
  } catch {
    return null;
  }
}

/** Error de la API con el campo que lo origino, cuando la API lo indica. */
export class ErrorApi extends Error {
  readonly estado: number;
  readonly campo?: string;

  constructor(mensaje: string, estado: number, campo?: string) {
    super(mensaje);
    this.name = "ErrorApi";
    this.estado = estado;
    this.campo = campo;
  }
}

type Metodo = "GET" | "POST" | "PUT" | "PATCH" | "DELETE";

/**
 * Modo demostracion: el prototipo navegable responde con datos en memoria,
 * sin backend ni base de datos. Se activa con VITE_MODO_DEMO=true.
 */
const MODO_DEMO = import.meta.env.VITE_MODO_DEMO === "true";

// ---------------------------------------------------------------------------
// Servidor dormido
//
// En el plan gratuito de Render el backend se apaga tras 15 minutos sin
// visitas y la primera peticion tarda uno o dos minutos en despertarlo. Si una
// peticion pasa de UMBRAL_LENTA_MS sin respuesta, se publica que el servidor
// esta despertando para que la interfaz lo avise (componentes/AvisoServidor).
// ---------------------------------------------------------------------------

export type FaseServidor = "normal" | "despertando" | "listo";

export interface EstadoServidor {
  fase: FaseServidor;
  /** Momento (ms) en que empezo la espera, para contar el tiempo transcurrido. */
  desde: number;
}

const UMBRAL_LENTA_MS = 3000;
const DURACION_LISTO_MS = 2500;

let estadoServidor: EstadoServidor = { fase: "normal", desde: 0 };
let peticionesLentas = 0;
let temporizadorListo: ReturnType<typeof setTimeout> | undefined;
const oyentesServidor = new Set<() => void>();

function cambiarEstadoServidor(fase: FaseServidor, desde = estadoServidor.desde) {
  estadoServidor = { fase, desde };
  oyentesServidor.forEach((oyente) => oyente());
}

export function suscribirEstadoServidor(oyente: () => void): () => void {
  oyentesServidor.add(oyente);
  return () => {
    oyentesServidor.delete(oyente);
  };
}

export function leerEstadoServidor(): EstadoServidor {
  return estadoServidor;
}

function empezoPeticionLenta(): void {
  peticionesLentas += 1;
  clearTimeout(temporizadorListo);
  if (estadoServidor.fase !== "despertando") {
    cambiarEstadoServidor("despertando", Date.now() - UMBRAL_LENTA_MS);
  }
}

/** `respondio` es falso si la peticion fallo sin respuesta (sin red, caido). */
function terminoPeticionLenta(respondio: boolean): void {
  peticionesLentas -= 1;
  if (peticionesLentas > 0) {
    return;
  }
  if (!respondio) {
    // El error ya lo muestra la pantalla que hizo la peticion.
    cambiarEstadoServidor("normal");
    return;
  }
  cambiarEstadoServidor("listo");
  temporizadorListo = setTimeout(
    () => cambiarEstadoServidor("normal"),
    DURACION_LISTO_MS,
  );
}

/**
 * Peticion ligera a /salud para ir despertando el servidor mientras el
 * jugador escribe sus datos en la portada.
 */
export function despertarServidor(): void {
  if (MODO_DEMO) {
    return;
  }
  peticion("GET", "/salud").catch(() => {
    // Si no responde, el error se vera cuando el jugador envie el formulario.
  });
}

async function peticion<T>(
  metodo: Metodo,
  ruta: string,
  cuerpo?: unknown,
): Promise<T> {
  if (MODO_DEMO) {
    const { responderSimulado } = await import("./simulado");
    try {
      return (await responderSimulado(metodo, ruta, cuerpo)) as T;
    } catch (e) {
      throw new ErrorApi(
        e instanceof Error ? e.message : "Error en el prototipo",
        400,
      );
    }
  }

  const cabeceras: Record<string, string> = {};
  if (cuerpo !== undefined) {
    cabeceras["Content-Type"] = "application/json";
  }
  const token = leerToken();
  if (token) {
    cabeceras.Authorization = `Bearer ${token}`;
  }

  let lenta = false;
  let respondio = false;
  const temporizadorLenta = setTimeout(() => {
    lenta = true;
    empezoPeticionLenta();
  }, UMBRAL_LENTA_MS);

  let respuesta: Response;
  try {
    respuesta = await fetch(`${BASE}${ruta}`, {
      method: metodo,
      headers: cabeceras,
      body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo),
    });
    respondio = true;
  } catch {
    throw new ErrorApi(
      "No se pudo contactar el servidor de Room Mind. Revisa que el backend este en ejecucion.",
      0,
    );
  } finally {
    clearTimeout(temporizadorLenta);
    if (lenta) {
      terminoPeticionLenta(respondio);
    }
  }

  if (respuesta.status === 204) {
    return undefined as T;
  }

  const texto = await respuesta.text();
  const datos = texto ? safeParse(texto) : null;

  if (!respuesta.ok) {
    const mensaje =
      (datos as { mensaje?: string } | null)?.mensaje ??
      `La peticion fallo con código ${respuesta.status}`;
    const campo = (datos as { campo?: string } | null)?.campo;
    throw new ErrorApi(mensaje, respuesta.status, campo);
  }

  return datos as T;
}

function safeParse(texto: string): unknown {
  try {
    return JSON.parse(texto);
  } catch {
    return texto;
  }
}

export const api = {
  get: <T>(ruta: string) => peticion<T>("GET", ruta),
  post: <T>(ruta: string, cuerpo?: unknown) => peticion<T>("POST", ruta, cuerpo ?? {}),
  put: <T>(ruta: string, cuerpo?: unknown) => peticion<T>("PUT", ruta, cuerpo ?? {}),
  patch: <T>(ruta: string, cuerpo?: unknown) => peticion<T>("PATCH", ruta, cuerpo ?? {}),
  del: <T>(ruta: string) => peticion<T>("DELETE", ruta),
};
