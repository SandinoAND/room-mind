import { useEffect, useState } from "react";
import { Link, NavLink, Outlet, useNavigate } from "react-router-dom";
import { api } from "../api/cliente";
import type { Notificacion } from "../api/tipos";
import { useSesion } from "../estado/SesionContexto";
import { Barra, Boton, Dialogo, Insignia, Sprite } from "./base";
import { SpriteAvatar } from "./SpriteAvatar";

/** Secciones del menu principal. */
const SECCIONES = [
  { ruta: "/panel", etiqueta: "Panel", glifo: "#" },
  { ruta: "/objetivos", etiqueta: "Misiones", glifo: "X" },
  { ruta: "/montana", etiqueta: "Montana", glifo: "^" },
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
  const { usuario, avatar, salir } = useSesion();
  const navegar = useNavigate();
  const [notificaciones, setNotificaciones] = useState<Notificacion[]>([]);
  const [verNotificaciones, setVerNotificaciones] = useState(false);

  const sinLeer = notificaciones.filter((n) => !n.leida).length;

  useEffect(() => {
    let activo = true;
    const cargar = async () => {
      try {
        const datos = await api.get<Notificacion[]>("/notificaciones");
        if (activo) {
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

  const marcarTodas = async () => {
    try {
      await api.patch("/notificaciones/leidas");
      setNotificaciones((previas) => previas.map((n) => ({ ...n, leida: true })));
    } catch {
      // Si falla, el usuario puede reintentar.
    }
  };

  const cerrarSesion = async () => {
    await salir();
    navegar("/");
  };

  return (
    <div style={{ minHeight: "100vh", display: "flex", flexDirection: "column" }}>
      {/* ------------------------------ Cabecera ------------------------------ */}
      <header
        style={{
          borderBottom: "4px solid var(--ceniza-500)",
          background: "var(--ceniza-800)",
          padding: "12px 16px",
          position: "sticky",
          top: 0,
          zIndex: 500,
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
            <div className="fila" style={{ gap: 10, minWidth: 240, flex: 1 }}>
              <SpriteAvatar
                apariencia={avatar}
                tamano={44}
              />
              <div style={{ flex: 1, minWidth: 160 }}>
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

          <div className="fila" style={{ gap: 8 }}>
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
            <Boton chico variante="fantasma" onClick={cerrarSesion}>
              Salir
            </Boton>
          </div>
        </div>
      </header>

      {/* -------------------------------- Menu -------------------------------- */}
      <nav
        style={{
          background: "var(--ceniza-700)",
          borderBottom: "4px solid var(--ceniza-600)",
          padding: "8px 16px",
        }}
      >
        <div
          style={{
            maxWidth: 1180,
            margin: "0 auto",
            display: "flex",
            gap: 6,
            flexWrap: "wrap",
          }}
        >
          {SECCIONES.map((seccion) => (
            <NavLink
              key={seccion.ruta}
              to={seccion.ruta}
              style={({ isActive }) => ({
                fontFamily: "var(--fuente-titulo)",
                fontSize: 9,
                textTransform: "uppercase",
                padding: "9px 11px",
                border: "3px solid",
                borderColor: isActive ? "var(--brasa)" : "var(--ceniza-500)",
                background: isActive ? "var(--brasa-oscura)" : "var(--ceniza-800)",
                color: isActive ? "var(--hueso)" : "var(--hueso-apagado)",
                borderBottom: "3px solid",
                display: "inline-flex",
                alignItems: "center",
                gap: 6,
              })}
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
          Room Mind - prototipo academico - Equipo Dinamita
        </span>
      </footer>

      {/* -------------------------- Notificaciones --------------------------- */}
      {verNotificaciones && (
        <Dialogo
          titulo="Avisos de la montana"
          onCerrar={() => setVerNotificaciones(false)}
        >
          {notificaciones.length === 0 ? (
            <p className="apagado">
              Todavia no hay avisos. Cuando cumplas tareas, suban tus niveles o
              se abra una mazmorra, apareceran aqui.
            </p>
          ) : (
            <>
              {sinLeer > 0 && (
                <div style={{ marginBottom: 12 }}>
                  <Boton chico variante="fantasma" onClick={marcarTodas}>
                    Marcar todas como leidas
                  </Boton>
                </div>
              )}
              <div
                className="columna"
                style={{ maxHeight: 420, overflowY: "auto", gap: 10 }}
              >
                {notificaciones.map((aviso) => (
                  <div
                    key={aviso.id}
                    className="fila"
                    style={{
                      alignItems: "flex-start",
                      gap: 10,
                      border: "3px solid var(--ceniza-500)",
                      padding: 10,
                      background: aviso.leida
                        ? "var(--ceniza-800)"
                        : "var(--ceniza-700)",
                      opacity: aviso.leida ? 0.65 : 1,
                    }}
                  >
                    <Sprite glifo={aviso.icono} tamano="chico" />
                    <div style={{ flex: 1 }}>
                      <div className="mono-titulo" style={{ fontSize: 9 }}>
                        {aviso.titulo}
                      </div>
                      <div className="pequeno">{aviso.mensaje}</div>
                      <div className="apagado pequeno">
                        {new Date(aviso.fecha).toLocaleString("es-CO")}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            </>
          )}
        </Dialogo>
      )}
    </div>
  );
}
