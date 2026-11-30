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

  let respuesta: Response;
  try {
    respuesta = await fetch(`${BASE}${ruta}`, {
      method: metodo,
      headers: cabeceras,
      body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo),
    });
  } catch {
    throw new ErrorApi(
      "No se pudo contactar el servidor de Room Mind. Revisa que el backend este en ejecucion.",
      0,
    );
  }

  if (respuesta.status === 204) {
    return undefined as T;
  }

  const texto = await respuesta.text();
  const datos = texto ? safeParse(texto) : null;

  if (!respuesta.ok) {
    const mensaje =
      (datos as { mensaje?: string } | null)?.mensaje ??
      `La peticion fallo con codigo ${respuesta.status}`;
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
