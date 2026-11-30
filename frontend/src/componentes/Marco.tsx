import { useEffect, useRef, useState } from "react";
import { Link, NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { api } from "../api/cliente";
import type { Notificacion, Usuario } from "../api/tipos";
import { useSesion } from "../estado/SesionContexto";
import { Barra, Boton, Dialogo, Insignia, Sprite } from "./base";
import { SpriteAvatar } from "./SpriteAvatar";

/** Secciones del menu principal. */
const SECCIONES = [
  { ruta: "/panel", etiqueta: "Panel", glifo: "#" },
  { ruta: "/objetivos", etiqueta: "Misiones", glifo: "X" },
  { ruta: "/montana", etiqueta: "Montaña", glifo: "^" },
  { ruta: "/mapa", etiqueta: "Mapa", glifo: "m" },
  { ruta: "/refugio", etiqueta: "Refugio", glifo: "B" },
  { ruta: "/inventario", etiqueta: "Inventario", glifo: "=" },
  { ruta: "/progreso", etiqueta: "Progreso", glifo: "%" },
  { ruta: "/eventos", etiqueta: "Eventos", glifo: "?" },
  { ruta: "/perfil", etiqueta: "Perfil", glifo: "@" },
];

/**
 * Marco de la aplicacion: barra superior con el estado del avatar, menu de
 * secciones y panel de notificaciones.
 */
export function Marco() {
  const { usuario, avatar, salir, setUsuario } = useSesion();
  const navegar = useNavigate();
  const { pathname } = useLocation();
  const botonMenu = useRef<HTMLButtonElement>(null);
  const [menuAbierto, setMenuAbierto] = useState(false);
  const seccionActual = SECCIONES.find(({ ruta }) =>
    pathname === ruta || pathname.startsWith(`${ruta}/`)
  );
  const [notificaciones, setNotificaciones] = useState<Notificacion[]>([]);
  const [verNotificaciones, setVerNotificaciones] = useState(false);

  const revisionAvisos = useRef(0);
  const [guardandoAvisos, setGuardandoAvisos] = useState(false);
  const [errorAvisos, setErrorAvisos] = useState(false);
  const sinLeer = notificaciones.filter((n) => !n.leida).length;

  useEffect(() => {
    let activo = true;
    const cargar = async () => {
      try {
        const revision = revisionAvisos.current;
        const datos = await api.get<Notificacion[]>("/notificaciones");
        if (activo && revision === revisionAvisos.current) {
          setNotificaciones(datos);
        }
      } catch {
        // Sin notificaciones no se bloquea la navegacion.
      }
    };
    void cargar();
    const intervalo = window.setInterval(cargar, 60000);
    return () => {
      activo = false;
      window.clearInterval(intervalo);
    };
  }, []);

  const marcarLeidas = async (id?: number) => {
    setGuardandoAvisos(true);
    setErrorAvisos(false);
    try {
      await api.patch(id === undefined ? "/notificaciones/leidas" : `/notificaciones/${id}/leida`);
      revisionAvisos.current += 1;
      setNotificaciones((previas) =>
        previas.map((aviso) =>
          id === undefined || aviso.id === id ? { ...aviso, leida: true } : aviso
        )
      );
    } catch {
      setErrorAvisos(true);
    } finally {
      setGuardandoAvisos(false);
    }
  };

  const cerrarSesion = async () => {
    await salir();
    navegar("/");
  };

  const [guardandoTema, setGuardandoTema] = useState(false);
  const [errorTema, setErrorTema] = useState(false);
  const temaClaro = usuario?.tema === "CLARO";
  const accionTema = temaClaro ? "Activar modo oscuro" : "Activar modo claro";

  const cambiarTema = async () => {
    setGuardandoTema(true);
    setErrorTema(false);
    try {
      const actualizado = await api.put<Usuario>("/usuarios/me/preferencias", {
        tema: temaClaro ? "OSCURO" : "CLARO",
      });
      setUsuario(actualizado);
    } catch {
      setErrorTema(true);
    } finally {
      setGuardandoTema(false);
    }
  };

  const selectorTema = (
    <button
      type="button"
      className="pixel-boton pixel-boton--fantasma pixel-boton--chico marco__tema"
      aria-label={accionTema}
      title={accionTema}
      disabled={guardandoTema}
      onClick={() => void cambiarTema()}
    >
      <svg aria-hidden="true" width="20" height="20" viewBox="0 0 24 24"
        fill="none" stroke="currentColor" strokeWidth="2"
        strokeLinecap="round" strokeLinejoin="round">
        {temaClaro ? (
          <path d="M20.9 13.35A9 9 0 0 1 10.65 3.1 9 9 0 1 0 20.9 13.35Z" />
        ) : (
          <>
            <circle cx="12" cy="12" r="4" />
            <path d="M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1.5 1.5m11 11L19 19M19 5l-1.5 1.5m-11 11L5 19" />
          </>
        )}
      </svg>
    </button>
  );

  return (
    <div style={{ minHeight: "100vh", display: "flex", flexDirection: "column" }}>
      {/* ------------------------------ Cabecera ------------------------------ */}
      <header
        className="marco__cabecera"
        style={{
          borderBottom: "4px solid var(--ceniza-500)",
          background: "var(--ceniza-800)",
          padding: "12px 16px",
          boxShadow: "0 4px 0 0 rgba(0,0,0,0.4)",
        }}
      >
        <div
          style={{
            maxWidth: 1180,
            margin: "0 auto",
            display: "flex",
            alignItems: "center",
            gap: 16,
            flexWrap: "wrap",
          }}
        >
          <Link to="/panel" style={{ borderBottom: "none" }}>
            <h1
              className="sin-margen"
              style={{ fontSize: 16, color: "var(--brasa)", letterSpacing: 1 }}
            >
              ROOM MIND
            </h1>
          </Link>

          {avatar && (
            <div className="fila marco__avatar">
              <SpriteAvatar
                apariencia={avatar}
                tamano={44}
              />
              <div style={{ flex: 1 }}>
                <div
                  className="fila fila--entre"
                  style={{ fontSize: 16, marginBottom: 3 }}
                >
                  <span className="mono-titulo" style={{ fontSize: 8 }}>
                    {avatar.nombre}
                  </span>
                  <span className="apagado pequeno">Nv {avatar.nivel}</span>
                </div>
                <Barra
                  valor={avatar.porcentajeNivel}
                  variante="exp"
                  texto={`${avatar.experiencia} XP`}
                />
              </div>
            </div>
          )}

          <div className="fila fila--envuelve" style={{ gap: 8 }}>
            {usuario?.penalizado && (
              <Insignia variante="sangre">
                Penalizado {usuario.tareasParaRedencion}
              </Insignia>
            )}
            <Boton
              chico
              variante="fantasma"
              onClick={() => setVerNotificaciones(true)}
              titulo="Notificaciones"
            >
              Avisos{sinLeer > 0 ? ` (${sinLeer})` : ""}
            </Boton>
            <div className="marco__tema-escritorio">{selectorTema}</div>
            <Boton chico variante="fantasma" onClick={cerrarSesion}>
              Salir
            </Boton>
          </div>
        </div>
      </header>

      {/* -------------------------------- Menu -------------------------------- */}
      <nav
        aria-label="Navegación principal"
        className="marco__navegacion"
        onKeyDown={(evento) => {
          if (evento.key === "Escape" && menuAbierto) {
            setMenuAbierto(false);
            botonMenu.current?.focus();
          }
        }}
        style={{
          background: "var(--ceniza-700)",
          borderBottom: "4px solid var(--ceniza-600)",
          padding: "8px 16px",
        }}
      >
        <div className="marco__menu-barra">
          <span className="mono-titulo">{seccionActual?.etiqueta}</span>
          <div className="fila marco__menu-acciones">
            {selectorTema}
            <button
              ref={botonMenu}
              type="button"
              className="pixel-boton pixel-boton--fantasma pixel-boton--chico"
              aria-expanded={menuAbierto}
              aria-controls="menu-secciones"
              onClick={() => setMenuAbierto((abierto) => !abierto)}
            >
              <span aria-hidden="true">{menuAbierto ? "×" : "☰"}</span>
              Menú
            </button>
          </div>
        </div>
        <div
          id="menu-secciones"
          className={menuAbierto ? "marco__menu marco__menu--abierto" : "marco__menu"}
        >
          {SECCIONES.map((seccion) => (
            <NavLink
              key={seccion.ruta}
              to={seccion.ruta}
              className="marco__enlace"
              onClick={(evento) => {
                if (evento.ctrlKey || evento.metaKey || evento.shiftKey || evento.altKey) return;
                if (menuAbierto && botonMenu.current?.getClientRects().length) {
                  botonMenu.current.focus({ preventScroll: true });
                }
                setMenuAbierto(false);
                window.scrollTo({ top: 0, behavior: "instant" });
              }}
            >
              <span aria-hidden>{seccion.glifo}</span>
              {seccion.etiqueta}
            </NavLink>
          ))}
        </div>
      </nav>

      {/* ----------------------------- Contenido ----------------------------- */}
      <main
        style={{
          flex: 1,
          padding: "22px 16px 48px",
          maxWidth: 1180,
          margin: "0 auto",
          width: "100%",
        }}
      >
        {errorTema && <p role="alert">No se pudo guardar el tema. Inténtalo de nuevo.</p>}
        <Outlet />
      </main>

      <footer
        style={{
          borderTop: "4px solid var(--ceniza-600)",
          background: "var(--ceniza-800)",
          padding: "12px 16px",
          textAlign: "center",
        }}
      >
        <span className="apagado pequeno">
          Room Mind - prototipo académico - Equipo Dinamita
        </span>
      </footer>

      {/* -------------------------- Notificaciones --------------------------- */}
      {verNotificaciones && (
        <Dialogo
          titulo="Avisos de la montaña"
          onCerrar={() => setVerNotificaciones(false)}
        >
          {notificaciones.length === 0 ? (
            <p className="apagado">
              Todavía no hay avisos. Cuando cumplas tareas, suban tus niveles o
              se abra una mazmorra, aparecerán aquí.
            </p>
          ) : (
            <>
              {errorAvisos && (
                <p role="alert" style={{ color: "var(--sangre)" }}>
                  No se pudo guardar la lectura. Inténtalo de nuevo.
                </p>
              )}
              {sinLeer > 0 && (
                <div style={{ marginBottom: 12 }}>
                  <Boton
                    chico
                    variante="fantasma"
                    deshabilitado={guardandoAvisos}
                    onClick={() => void marcarLeidas()}
                  >
                    Marcar todas como leídas
                  </Boton>
                </div>
              )}
              <div
                className="columna"
                style={{ maxHeight: "min(420px, 55dvh)", overflowY: "auto", gap: 12, paddingRight: 4 }}
              >
                {notificaciones.map((aviso) => (
                  <button
                    type="button"
                    key={aviso.id}
                    disabled={aviso.leida || guardandoAvisos}
                    onClick={() => void marcarLeidas(aviso.id)}
                    className="fila"
                    style={{
                      textAlign: "left",
                      font: "inherit",
                      color: "var(--hueso)",
                      cursor: aviso.leida || guardandoAvisos ? "default" : "pointer",
                      minHeight: 44,
                      flexShrink: 0,
                      alignItems: "flex-start",
                      gap: 10,
                      border: `3px solid var(--${aviso.leida ? "ceniza-500" : "brasa-oscura"})`,
                      padding: 12,
                      background: aviso.leida
                        ? "var(--ceniza-800)"
                        : "var(--ceniza-700)",
                      opacity: aviso.leida ? 0.65 : 1,
                    }}
                  >
                    <Sprite glifo={aviso.icono} tamano="chico" />
                    <span style={{ flex: 1, display: "grid", gap: 6 }}>
                      <span className="mono-titulo" style={{ fontSize: 9 }}>
                        {aviso.titulo}
                      </span>
                      <span className="pequeno">{aviso.mensaje}</span>
                      {!aviso.leida && (
                        <span className="apagado pequeno">Marcar como leído</span>
                      )}
                      <span className="apagado pequeno">
                        {new Date(aviso.fecha).toLocaleString("es-CO", { dateStyle: "medium", timeStyle: "short" })}
                      </span>
                    </span>
                  </button>
                ))}
              </div>
            </>
          )}
        </Dialogo>
      )}
    </div>
  );
}
