import { useCallback, useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ErrorApi, api } from "../api/cliente";
import type {
  Dashboard,
  EventoEspecial,
  Sospecha,
  Tarea,
} from "../api/tipos";
import {
  Aviso,
  Barra,
  Boton,
  Cargando,
  Dialogo,
  Insignia,
  Panel,
  Sprite,
  Vacio,
} from "../componentes/base";
import { CompletarTarea } from "../componentes/CompletarTarea";
import { RetratoAvatar } from "../componentes/SpriteAvatar";
import { useSesion } from "../estado/SesionContexto";

/**
 * Panel principal (HE-06-HU01): nivel, experiencia, misiones activas, tareas
 * de hoy y ultimos logros en una sola vista. Aqui tambien aparecen los eventos
 * especiales (HE-12-HU01) y los avisos de sospecha pendientes (HE-10-HU04).
 */
export function PanelPrincipal() {
  const { refrescar } = useSesion();
  const navegar = useNavigate();

  const [datos, setDatos] = useState<Dashboard | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [tareaActiva, setTareaActiva] = useState<Tarea | null>(null);
  const [evento, setEvento] = useState<EventoEspecial | null>(null);
  const [respuestaEvento, setRespuestaEvento] = useState<string | null>(null);
  const [sospechas, setSospechas] = useState<Sospecha[]>([]);

  const cargar = useCallback(async () => {
    try {
      const resultado = await api.get<Dashboard>("/dashboard");
      setDatos(resultado);
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo cargar el panel");
    }
  }, []);

  useEffect(() => {
    void cargar();
    // Eventos especiales y revisiones pendientes se consultan al entrar.
    void api
      .get<{ hayEvento: boolean; evento?: EventoEspecial }>("/eventos/pendiente")
      .then((respuesta) => {
        if (respuesta.hayEvento && respuesta.evento) {
          setEvento(respuesta.evento);
        }
      })
      .catch(() => undefined);
    void api
      .get<Sospecha[]>("/honestidad/sospechas/pendientes")
      .then(setSospechas)
      .catch(() => undefined);
  }, [cargar]);

  const responderEvento = async (participa: boolean) => {
    if (!evento) {
      return;
    }
    try {
      const salida = await api.post<{ mensaje: string }>(
        `/eventos/${evento.id}/responder`,
        { participa },
      );
      setRespuestaEvento(salida.mensaje);
      await Promise.all([cargar(), refrescar()]);
    } catch (e) {
      setRespuestaEvento(
        e instanceof ErrorApi ? e.message : "No se pudo responder el evento",
      );
    }
  };

  if (error) {
    return <Aviso variante="error">{error}</Aviso>;
  }
  if (!datos) {
    return <Cargando texto="Mirando la ladera" />;
  }

  const { avatar, estadisticas } = datos;

  return (
    <div className="columna" style={{ gap: 20 }}>
      {/* --------------------------- Avisos urgentes ----------------------- */}
      {sospechas.length > 0 && (
        <Panel titulo="Revisión pendiente" variante="peligro">
          {sospechas.map((sospecha) => (
            <div key={sospecha.id} style={{ marginBottom: 12 }}>
              <p className="sin-margen">
                <strong style={{ color: "var(--sangre)" }}>
                  {sospecha.motivo}
                </strong>
              </p>
              <p className="apagado pequeno">
                {sospecha.aviso} Te quedan {sospecha.horasParaResponder} horas
                para responder.
              </p>
            </div>
          ))}
          <Link to="/perfil">
            <Boton chico variante="peligro">
              Revisar mi registro
            </Boton>
          </Link>
        </Panel>
      )}

      {datos.mazmorrasDisponibles.length > 0 && (
        <Panel titulo="Mazmorra abierta" variante="brasa">
          {datos.mazmorrasDisponibles.map((objetivo) => (
            <div
              key={objetivo.id}
              className="fila fila--entre fila--envuelve"
              style={{ gap: 12, marginBottom: 10 }}
            >
              <div className="fila" style={{ gap: 12 }}>
                <Sprite glifo="X" color="var(--sangre)" />
                <div>
                  <div className="mono-titulo">{objetivo.enemigoNombre}</div>
                  <div className="apagado pequeno">
                    {objetivo.ambienteMazmorra} - preparación{" "}
                    {objetivo.nivelPreparacion}/100
                  </div>
                </div>
              </div>
              <Boton
                chico
                onClick={() => navegar(`/mazmorra/${objetivo.id}`)}
              >
                Entrar
              </Boton>
            </div>
          ))}
        </Panel>
      )}

      {/* ------------------------------ Cabecera --------------------------- */}
      <div
        className="rejilla rejilla--2"
        style={{
          gap: 20,
          alignItems: "start",
        }}
      >
        <Panel titulo="Tu personaje">
          <div className="fila fila--envuelve" style={{ gap: 16, alignItems: "flex-start" }}>
            <RetratoAvatar apariencia={avatar} tamano={120} animado />
            <div style={{ flex: 1, minWidth: "min(100%, 150px)" }}>
              <h3 className="sin-margen">{avatar.nombre}</h3>
              <div
                className="mono-titulo"
                style={{ color: "var(--brasa-clara)", marginBottom: 10 }}
              >
                {avatar.claseNombre} - Nivel {avatar.nivel}
              </div>
              <Barra
                valor={avatar.porcentajeNivel}
                variante="exp"
                texto={`${avatar.porcentajeNivel}%`}
                alta
              />
              <p className="apagado pequeno" style={{ marginTop: 8 }}>
                {avatar.experienciaRestante} XP para el nivel {avatar.nivel + 1}
              </p>
              <div className="fila fila--envuelve" style={{ gap: 6 }}>
                <Insignia variante="oro">Racha {datos.racha}</Insignia>
                <Insignia variante="cielo">
                  {datos.tareasCumplidasTotales} tareas
                </Insignia>
              </div>
            </div>
          </div>
        </Panel>

        <Panel titulo="Como vas">
          <div className="rejilla rejilla--2" style={{ gap: 12 }}>
            <Metrica
              valor={estadisticas.objetivosEnCurso}
              etiqueta="En curso"
              color="var(--cielo)"
            />
            <Metrica
              valor={estadisticas.objetivosSuperados}
              etiqueta="Superados"
              color="var(--musgo)"
            />
            <Metrica
              valor={estadisticas.objetivosFallidos}
              etiqueta="Fallidos"
              color="var(--sangre)"
            />
            <Metrica
              valor={`${estadisticas.porcentajeCumplimiento}%`}
              etiqueta="Cumplimiento"
              color="var(--oro)"
            />
          </div>
          <div style={{ marginTop: 14 }}>
            <Link to="/progreso">
              <Boton chico variante="fantasma">
                Ver estadísticas completas
              </Boton>
            </Link>
          </div>
        </Panel>
      </div>

      {/* ---------------------------- Tareas de hoy ------------------------ */}
      <Panel titulo="Tareas de hoy">
        {datos.tareasDeHoy.length === 0 ? (
          <Vacio
            glifo="-"
            titulo="No hay tareas pendientes para hoy"
            detalle="O ya cumpliste todo lo del periodo, o todavía no tienes un objetivo en preparación."
            accion={
              <Link to="/objetivos/nuevo">
                <Boton>Registrar un objetivo</Boton>
              </Link>
            }
          />
        ) : (
          <div className="columna" style={{ gap: 10 }}>
            {datos.tareasDeHoy.map((tarea) => (
              <div
                key={tarea.id}
                className="fila fila--entre fila--envuelve"
                style={{
                  gap: 12,
                  border: "3px solid var(--ceniza-500)",
                  background: "var(--ceniza-900)",
                  padding: 12,
                }}
              >
                <div className="fila" style={{ gap: 12, flex: 1, minWidth: "min(100%, 220px)" }}>
                  <Sprite glifo="o" tamano="chico" color="var(--musgo)" />
                  <div>
                    <div>{tarea.titulo}</div>
                    <div className="apagado pequeno">
                      {tarea.objetivoTitulo} - {tarea.periodicidad.toLowerCase()}{" "}
                      - vence {tarea.periodoFin} - {tarea.experienciaBase} XP
                      {tarea.requiereEvidencia && " - requiere evidencia"}
                    </div>
                  </div>
                </div>
                <Boton chico variante="exito" onClick={() => setTareaActiva(tarea)}>
                  Cumplir
                </Boton>
              </div>
            ))}
          </div>
        )}
      </Panel>

      {/* ------------------------- Objetivos activos ----------------------- */}
      <Panel titulo="Misiones activas">
        {datos.objetivosActivos.length === 0 ? (
          <Vacio
            glifo="X"
            titulo="Ningún enemigo te espera"
            detalle="Convierte tu primera meta en una misión: el sistema le pondra nombre, biografía y una mazmorra."
            accion={
              <Link to="/objetivos/nuevo">
                <Boton>Crear mi primera misión</Boton>
              </Link>
            }
          />
        ) : (
          <div className="rejilla rejilla--2">
            {datos.objetivosActivos.map((objetivo) => (
              <Link
                key={objetivo.id}
                to={`/objetivos/${objetivo.id}`}
                style={{ borderBottom: "none" }}
              >
                <div
                  style={{
                    border: `3px solid ${
                      objetivo.proximoAVencer
                        ? "var(--sangre)"
                        : "var(--ceniza-500)"
                    }`,
                    background: "var(--ceniza-900)",
                    padding: 12,
                    height: "100%",
                  }}
                >
                  <div className="fila fila--entre" style={{ marginBottom: 8 }}>
                    <Insignia color={objetivo.categoriaColor}>
                      {objetivo.categoriaIcono} {objetivo.categoriaNombre}
                    </Insignia>
                    <Insignia color={objetivo.dificultadColor}>
                      {objetivo.dificultadNombre}
                    </Insignia>
                  </div>
                  <h3 className="sin-margen" style={{ fontSize: 11 }}>
                    {objetivo.titulo}
                  </h3>
                  <p className="apagado pequeno" style={{ marginBottom: 8 }}>
                    {objetivo.enemigoNombre}
                  </p>
                  <Barra
                    valor={objetivo.nivelPreparacion}
                    variante="preparacion"
                    texto={`Preparacion ${objetivo.nivelPreparacion}%`}
                  />
                  <div
                    className="fila fila--entre pequeno"
                    style={{ marginTop: 8 }}
                  >
                    <span className="apagado">
                      {objetivo.tareasCumplidas}/{objetivo.tareasTotales} tareas
                    </span>
                    <span
                      style={{
                        color: objetivo.proximoAVencer
                          ? "var(--sangre)"
                          : "var(--hueso-apagado)",
                      }}
                    >
                      {objetivo.diasRestantes >= 0
                        ? `${objetivo.diasRestantes} dias`
                        : "plazo vencido"}
                    </span>
                  </div>
                </div>
              </Link>
            ))}
          </div>
        )}
      </Panel>

      {/* ----------------------------- Logros ----------------------------- */}
      {datos.ultimosLogros.length > 0 && (
        <Panel titulo="Insignias">
          <div className="fila fila--envuelve" style={{ gap: 14 }}>
            {datos.ultimosLogros.map((logro) => (
              <div
                key={logro.codigo}
                className="fila"
                style={{
                  gap: 10,
                  opacity: logro.desbloqueado ? 1 : 0.4,
                  border: "3px solid var(--ceniza-500)",
                  padding: 8,
                  minWidth: "min(100%, 220px)",
                }}
              >
                <Sprite
                  glifo={logro.icono}
                  tamano="chico"
                  color={logro.desbloqueado ? "var(--oro)" : "var(--ceniza-300)"}
                />
                <div>
                  <div className="mono-titulo" style={{ fontSize: 8 }}>
                    {logro.nombre}
                  </div>
                  <div className="apagado pequeno">{logro.descripcion}</div>
                </div>
              </div>
            ))}
          </div>
        </Panel>
      )}

      {/* --------------------------- Dialogos ----------------------------- */}
      {tareaActiva && (
        <CompletarTarea
          tarea={tareaActiva}
          onCerrar={() => {
            setTareaActiva(null);
            void cargar();
            void refrescar();
          }}
          onCompletada={() => undefined}
        />
      )}

      {evento && (
        <Dialogo
          titulo="Evento inesperado"
          onCerrar={() => {
            setEvento(null);
            setRespuestaEvento(null);
          }}
        >
          <div className="centrado">
            <Sprite glifo={evento.sprite} tamano="grande" color="var(--violeta)" />
            <h3 style={{ marginTop: 14 }}>{evento.nombre}</h3>
          </div>
          <p>{evento.descripcion}</p>
          {respuestaEvento ? (
            <Aviso variante="exito">{respuestaEvento}</Aviso>
          ) : (
            <div className="fila" style={{ gap: 10, marginTop: 14 }}>
              <Boton variante="exito" onClick={() => void responderEvento(true)}>
                Participar
              </Boton>
              <Boton
                variante="fantasma"
                onClick={() => void responderEvento(false)}
              >
                Seguir de largo
              </Boton>
            </div>
          )}
          <p className="apagado pequeno" style={{ marginTop: 10 }}>
            Rechazar un evento nunca aplica penalización.
          </p>
        </Dialogo>
      )}
    </div>
  );
}

function Metrica({
  valor,
  etiqueta,
  color,
}: {
  valor: number | string;
  etiqueta: string;
  color: string;
}) {
  return (
    <div
      style={{
        border: "3px solid var(--ceniza-500)",
        background: "var(--ceniza-900)",
        padding: "10px 12px",
      }}
    >
      <div className="mono-titulo" style={{ fontSize: 16, color }}>
        {valor}
      </div>
      <div className="apagado pequeno">{etiqueta}</div>
    </div>
  );
}
