import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { ErrorApi, api, despertarServidor } from "../api/cliente";
import type { Sesion } from "../api/tipos";
import { Aviso, Boton, Campo, Panel } from "../componentes/base";
import { SpriteAvatar } from "../componentes/SpriteAvatar";
import { useSesion } from "../estado/SesionContexto";

type Vista = "login" | "registro" | "recuperar" | "restablecer";

/**
 * Puerta de entrada al mundo: registro, inicio de sesion y recuperacion de
 * contrasena (epica HE-01, historias HU01 a HU03).
 */
export function Portada() {
  const { entrar } = useSesion();
  const navegar = useNavigate();

  const [vista, setVista] = useState<Vista>("login");
  const [nombre, setNombre] = useState("");
  const [correo, setCorreo] = useState("");
  const [password, setPassword] = useState("");
  const [token, setToken] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [campoError, setCampoError] = useState<string | undefined>();
  const [mensaje, setMensaje] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);

  // Si el servidor dormia, empieza a despertar mientras el jugador escribe.
  useEffect(() => {
    despertarServidor();
  }, []);

  const limpiar = () => {
    setError(null);
    setCampoError(undefined);
    setMensaje(null);
  };

  const manejarError = (e: unknown) => {
    if (e instanceof ErrorApi) {
      setError(e.message);
      setCampoError(e.campo);
    } else {
      setError("Ocurrió un error inesperado. Inténtalo de nuevo.");
    }
  };

  const enviar = async (evento: React.FormEvent) => {
    evento.preventDefault();
    limpiar();
    setEnviando(true);
    try {
      if (vista === "registro") {
        const sesion = await api.post<Sesion>("/usuarios/registro", {
          nombre,
          correo,
          password,
        });
        await entrar(sesion);
        navegar("/crear-avatar");
      } else if (vista === "login") {
        const sesion = await api.post<Sesion>("/usuarios/login", {
          correo,
          password,
        });
        await entrar(sesion);
        navegar("/panel");
      } else if (vista === "recuperar") {
        const respuesta = await api.post<{
          mensaje: string;
          tokenDemostracion?: string;
        }>("/usuarios/recuperar-password", { correo });
        setMensaje(respuesta.mensaje);
        if (respuesta.tokenDemostracion) {
          setToken(respuesta.tokenDemostracion);
          setVista("restablecer");
          setMensaje(
            "Enlace generado. En el prototipo el código se muestra aquí mismo en vez de enviarse por correo.",
          );
        }
      } else {
        await api.post("/usuarios/restablecer-password", {
          correo,
          token,
          password,
        });
        setMensaje("Tu contraseña quedó actualizada. Ya puedes iniciar sesión.");
        setVista("login");
        setPassword("");
      }
    } catch (e) {
      manejarError(e);
    } finally {
      setEnviando(false);
    }
  };

  const titulos: Record<Vista, string> = {
    login: "Vuelve a la montaña",
    registro: "Llega a la orilla",
    recuperar: "Perdiste el paso",
    restablecer: "Define una contraseña nueva",
  };

  return (
    <div
      style={{
        minHeight: "100vh",
        display: "grid",
        placeItems: "center",
        padding: 20,
      }}
    >
      <div className="portada__contenido">
        {/* ------------------------ Presentacion del mundo ------------------- */}
        <div>
          <h1
            style={{
              fontSize: 30,
              color: "var(--brasa)",
              lineHeight: 1.4,
              marginBottom: 18,
            }}
          >
            ROOM
            <br />
            MIND
          </h1>
          <p style={{ maxWidth: 420 }}>
            Antes de la montaña había un mar, y en ese mar flotaba todo lo que
            el mundo no llegó a hacer. Cada promesa rota se hundía y, al tocar
            el fondo, se volvía ceniza.
          </p>
          <p style={{ maxWidth: 420 }} className="apagado">
            Tus metas aquí no son una lista de tareas: son enemigos con nombre y
            biografía que te esperan al final de un plazo. Prepárate, sube, y
            enfréntalos.
          </p>
          <div className="fila fila--envuelve" style={{ marginTop: 20, gap: 14 }}>
            <SpriteAvatar
              apariencia={{
                tonoPiel: "medio",
                colorCabello: "castano",
                colorOjos: "miel",
                rasgo: "neutro",
                estiloVisual: "verde",
                etapaVisual: 3,
              }}
              tamano={88}
              animado
            />
            <SpriteAvatar
              apariencia={{
                tonoPiel: "oscuro",
                colorCabello: "blanco",
                colorOjos: "ambar",
                rasgo: "cicatriz",
                estiloVisual: "rojo",
                etapaVisual: 5,
              }}
              tamano={88}
              animado
            />
            <SpriteAvatar
              apariencia={{
                tonoPiel: "claro",
                colorCabello: "azul",
                colorOjos: "azul",
                rasgo: "antifaz",
                estiloVisual: "violeta",
                etapaVisual: 4,
              }}
              tamano={88}
              animado
            />
          </div>
        </div>

        {/* ------------------------------ Formulario ------------------------- */}
        <Panel titulo={titulos[vista]} variante="brasa">
          {error && <Aviso variante="error">{error}</Aviso>}
          {mensaje && <Aviso variante="exito">{mensaje}</Aviso>}

          <form onSubmit={enviar}>
            {vista === "registro" && (
              <Campo
                etiqueta="¿Cómo te llamas?"
                error={campoError === "nombre" ? error : null}
              >
                <input
                  value={nombre}
                  onChange={(e) => setNombre(e.target.value)}
                  placeholder="Tu nombre"
                  required
                  maxLength={80}
                />
              </Campo>
            )}

            <Campo
              etiqueta="Correo"
              error={campoError === "correo" ? error : null}
            >
              <input
                type="email"
                value={correo}
                onChange={(e) => setCorreo(e.target.value)}
                placeholder="tucorreo@ejemplo.com"
                required
              />
            </Campo>

            {vista === "restablecer" && (
              <Campo
                etiqueta="Código de recuperación"
                error={campoError === "token" ? error : null}
                ayuda="Válido por 30 minutos desde que lo solicitaste."
              >
                <input
                  value={token}
                  onChange={(e) => setToken(e.target.value)}
                  required
                />
              </Campo>
            )}

            {vista !== "recuperar" && (
              <Campo
                etiqueta={
                  vista === "restablecer" ? "Contraseña nueva" : "Contraseña"
                }
                error={campoError === "password" ? error : null}
                ayuda={
                  vista === "login"
                    ? undefined
                    : "Mínimo 8 caracteres. Se guarda cifrada con bcrypt."
                }
              >
                <input
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                  minLength={vista === "login" ? undefined : 8}
                />
              </Campo>
            )}

            <Boton tipo="submit" bloque deshabilitado={enviando}>
              {enviando
                ? "Enviando..."
                : vista === "login"
                  ? "Iniciar sesión"
                  : vista === "registro"
                    ? "Crear mi cuenta"
                    : vista === "recuperar"
                      ? "Enviar enlace"
                      : "Guardar contraseña"}
            </Boton>
          </form>

          <div
            className="columna"
            style={{ marginTop: 18, gap: 8, alignItems: "flex-start" }}
          >
            {vista !== "login" && (
              <button
                className="pixel-boton pixel-boton--fantasma pixel-boton--chico"
                onClick={() => {
                  limpiar();
                  setVista("login");
                }}
              >
                Ya tengo cuenta
              </button>
            )}
            {vista !== "registro" && (
              <button
                className="pixel-boton pixel-boton--fantasma pixel-boton--chico"
                onClick={() => {
                  limpiar();
                  setVista("registro");
                }}
              >
                Quiero registrarme
              </button>
            )}
            {vista === "login" && (
              <button
                className="pixel-boton pixel-boton--fantasma pixel-boton--chico"
                onClick={() => {
                  limpiar();
                  setVista("recuperar");
                }}
              >
                Olvidé mi contraseña
              </button>
            )}
          </div>
        </Panel>
      </div>
    </div>
  );
}
