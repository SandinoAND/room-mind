import { useCallback, useEffect, useState } from "react";
import { ErrorApi, api } from "../api/cliente";
import type {
  ResultadoRevision,
  Sospecha,
  Tema,
  Usuario,
} from "../api/tipos";
import {
  Aviso,
  Boton,
  Campo,
  Dialogo,
  Insignia,
  Panel,
  Sprite,
} from "../componentes/base";
import { RetratoAvatar } from "../componentes/SpriteAvatar";
import { useSesion } from "../estado/SesionContexto";

/**
 * Perfil, configuracion y revisiones de honestidad.
 *
 * Reune la edicion de perfil (HE-01-HU05), las preferencias de notificaciones
 * y de tema y sonido (HE-07-HU01 y HU02) y la revision de las sospechas con el
 * evento del dios de las mentiras (HE-10-HU04 y HU05).
 */
export function Perfil() {
  const { usuario, avatar, setUsuario, refrescar } = useSesion();

  const [nombre, setNombre] = useState(usuario?.nombre ?? "");
  const [correo, setCorreo] = useState(usuario?.correo ?? "");
  const [mensaje, setMensaje] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [campoError, setCampoError] = useState<string | undefined>();

  const [sospechas, setSospechas] = useState<Sospecha[]>([]);
  const [enRevision, setEnRevision] = useState<Sospecha | null>(null);
  const [comentario, setComentario] = useState("");
  const [castigo, setCastigo] = useState<ResultadoRevision | null>(null);

  const cargarSospechas = useCallback(async () => {
    try {
      setSospechas(await api.get<Sospecha[]>("/honestidad/sospechas"));
    } catch {
      setSospechas([]);
    }
  }, []);

  useEffect(() => {
    void cargarSospechas();
  }, [cargarSospechas]);

  useEffect(() => {
    setNombre(usuario?.nombre ?? "");
    setCorreo(usuario?.correo ?? "");
  }, [usuario]);

  if (!usuario || !avatar) {
    return <Aviso variante="error">No hay una sesion activa.</Aviso>;
  }

  const guardarPerfil = async () => {
    setError(null);
    setMensaje(null);
    setCampoError(undefined);
    try {
      const actualizado = await api.put<Usuario>(
        `/usuarios/${usuario.id}/perfil`,
        { nombre, correo },
      );
      setUsuario(actualizado);
      setMensaje("Tu perfil quedo actualizado.");
    } catch (e) {
      if (e instanceof ErrorApi) {
        setError(e.message);
        setCampoError(e.campo);
      } else {
        setError("No se pudo actualizar el perfil");
      }
    }
  };

  const guardarPreferencias = async (cambios: Record<string, unknown>) => {
    try {
      const actualizado = await api.put<Usuario>(
        "/usuarios/me/preferencias",
        cambios,
      );
      setUsuario(actualizado);
    } catch (e) {
      setError(
        e instanceof ErrorApi ? e.message : "No se pudieron guardar las preferencias",
      );
    }
  };

  const responderSospecha = async (reconoce: boolean) => {
    if (!enRevision) {
      return;
    }
    try {
      const salida = await api.post<ResultadoRevision>(
        `/honestidad/sospechas/${enRevision.id}/revisar`,
        { reconoce, comentario },
      );
      setEnRevision(null);
      setComentario("");
      if (salida.resultado === "CONFIRMADA") {
        setCastigo(salida);
      } else {
        setMensaje(salida.mensaje);
      }
      await Promise.all([cargarSospechas(), refrescar()]);
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo registrar la revision");
    }
  };

  const pendientes = sospechas.filter(
    (sospecha) =>
      sospecha.estado === "REGISTRADA" || sospecha.estado === "EN_REVISION",
  );

  return (
    <div className="columna" style={{ gap: 18 }}>
      <h1 className="sin-margen">Tu cuenta</h1>

      {error && <Aviso variante="error">{error}</Aviso>}
      {mensaje && <Aviso variante="exito">{mensaje}</Aviso>}

      {usuario.penalizado && (
        <Panel titulo="Marca del dios de las mentiras" variante="peligro">
          <p>
            Tu avatar carga una penalizacion temporal: la experiencia que ganas
            cuenta a la mitad. Cumple honestamente{" "}
            <strong>{usuario.tareasParaRedencion}</strong> tarea(s) mas y la
            marca se borra sola.
          </p>
        </Panel>
      )}

      {/* ------------------------- Revisiones ----------------------------- */}
      {pendientes.length > 0 && (
        <Panel titulo="Revisiones pendientes" variante="peligro">
          <p className="apagado">
            El sistema detecto algo raro en estos registros. No se aplico ningun
            castigo: revisa y decide tu.
          </p>
          <div className="columna" style={{ gap: 10 }}>
            {pendientes.map((sospecha) => (
              <div
                key={sospecha.id}
                style={{
                  border: "3px solid var(--sangre)",
                  padding: 12,
                  background: "var(--ceniza-900)",
                }}
              >
                <div className="mono-titulo" style={{ fontSize: 9 }}>
                  {sospecha.motivo}
                </div>
                <p className="apagado pequeno" style={{ margin: "8px 0" }}>
                  {sospecha.evidencia}
                </p>
                <div className="fila fila--entre fila--envuelve" style={{ gap: 10 }}>
                  <Insignia variante="sangre">
                    {sospecha.horasParaResponder} h para responder
                  </Insignia>
                  <Boton chico onClick={() => setEnRevision(sospecha)}>
                    Revisar
                  </Boton>
                </div>
              </div>
            ))}
          </div>
        </Panel>
      )}

      <div
        style={{
          display: "grid",
          gap: 18,
          gridTemplateColumns: "repeat(auto-fit, minmax(300px, 1fr))",
        }}
      >
        {/* ---------------------------- Perfil ---------------------------- */}
        <Panel titulo="Datos personales">
          <div className="centrado" style={{ marginBottom: 16 }}>
            <RetratoAvatar apariencia={avatar} tamano={120} />
            <div className="mono-titulo" style={{ marginTop: 10 }}>
              {avatar.nombre} - Nv {avatar.nivel}
            </div>
            <div className="apagado pequeno">{avatar.claseNombre}</div>
          </div>

          <Campo
            etiqueta="Nombre"
            error={campoError === "nombre" ? error : null}
          >
            <input value={nombre} onChange={(e) => setNombre(e.target.value)} />
          </Campo>
          <Campo
            etiqueta="Correo"
            error={campoError === "correo" ? error : null}
          >
            <input
              type="email"
              value={correo}
              onChange={(e) => setCorreo(e.target.value)}
            />
          </Campo>
          <Boton onClick={guardarPerfil}>Guardar cambios</Boton>

          <p className="apagado pequeno" style={{ marginTop: 14 }}>
            Te registraste el{" "}
            {new Date(usuario.fechaRegistro).toLocaleDateString("es-CO")}.
          </p>
        </Panel>

        {/* -------------------------- Preferencias ------------------------ */}
        <div className="columna">
          <Panel titulo="Apariencia y sonido">
            <div style={{ marginBottom: 16 }}>
              <span className="campo__etiqueta">Tema</span>
              <div className="fila" style={{ gap: 8 }}>
                {(["OSCURO", "CLARO"] as Tema[]).map((tema) => (
                  <button
                    key={tema}
                    className={`pixel-boton pixel-boton--chico${
                      usuario.tema === tema ? "" : " pixel-boton--fantasma"
                    }`}
                    onClick={() => void guardarPreferencias({ tema })}
                  >
                    {tema === "OSCURO" ? "Oscuro" : "Claro"}
                  </button>
                ))}
              </div>
            </div>

            <Interruptor
              etiqueta="Efectos de sonido"
              activo={usuario.sonidoActivo}
              onCambio={(valor) =>
                void guardarPreferencias({ sonidoActivo: valor })
              }
            />
          </Panel>

          <Panel titulo="Notificaciones">
            <Interruptor
              etiqueta="Avisos de misiones"
              activo={usuario.notificarMisiones}
              onCambio={(valor) =>
                void guardarPreferencias({ notificarMisiones: valor })
              }
            />
            <Interruptor
              etiqueta="Avisos de logros y recompensas"
              activo={usuario.notificarLogros}
              onCambio={(valor) =>
                void guardarPreferencias({ notificarLogros: valor })
              }
            />
            <Interruptor
              etiqueta="Recordatorios de fechas limite"
              activo={usuario.notificarRecordatorios}
              onCambio={(valor) =>
                void guardarPreferencias({ notificarRecordatorios: valor })
              }
            />

            <Campo
              etiqueta="Antelacion del recordatorio (horas)"
              ayuda="Con cuanto tiempo quieres que te avisemos antes de una fecha limite."
            >
              <input
                type="number"
                min={1}
                max={336}
                value={usuario.antelacionRecordatorioHoras}
                onChange={(e) =>
                  void guardarPreferencias({
                    antelacionRecordatorioHoras: Number(e.target.value),
                  })
                }
              />
            </Campo>
          </Panel>
        </div>
      </div>

      {/* ------------------------- Historial honestidad ------------------- */}
      {sospechas.length > pendientes.length && (
        <Panel titulo="Historial de revisiones">
          <div className="columna" style={{ gap: 10 }}>
            {sospechas
              .filter(
                (sospecha) =>
                  sospecha.estado === "CONFIRMADA" ||
                  sospecha.estado === "DESCARTADA",
              )
              .map((sospecha) => (
                <div
                  key={sospecha.id}
                  className="fila fila--entre fila--envuelve"
                  style={{
                    gap: 10,
                    border: "3px solid var(--ceniza-500)",
                    borderLeft: `8px solid ${
                      sospecha.estado === "CONFIRMADA"
                        ? "var(--sangre)"
                        : "var(--musgo)"
                    }`,
                    padding: 10,
                    background: "var(--ceniza-900)",
                  }}
                >
                  <div style={{ flex: 1, minWidth: 220 }}>
                    <div className="pequeno">{sospecha.motivo}</div>
                    <div className="apagado pequeno">
                      {new Date(sospecha.fechaDeteccion).toLocaleDateString(
                        "es-CO",
                      )}
                    </div>
                  </div>
                  <Insignia
                    variante={
                      sospecha.estado === "CONFIRMADA" ? "sangre" : "musgo"
                    }
                  >
                    {sospecha.estado === "CONFIRMADA"
                      ? `-${sospecha.experienciaRevertida} XP`
                      : "descartada"}
                  </Insignia>
                </div>
              ))}
          </div>
        </Panel>
      )}

      {/* ---------------------------- Dialogos ---------------------------- */}
      {enRevision && (
        <Dialogo
          titulo="Revisa tu registro"
          variante="peligro"
          onCerrar={() => setEnRevision(null)}
        >
          <p>
            <strong style={{ color: "var(--sangre)" }}>
              {enRevision.motivo}
            </strong>
          </p>
          <p className="apagado pequeno">{enRevision.evidencia}</p>
          <Aviso variante="alerta">
            Si tu registro era real, confirmalo y no pasa nada. Si reconoces que
            no lo era, se revierte exactamente lo que ganaste de mas.
          </Aviso>

          <Campo etiqueta="Quieres agregar algo (opcional)">
            <textarea
              value={comentario}
              onChange={(e) => setComentario(e.target.value)}
              maxLength={400}
            />
          </Campo>

          <div className="fila fila--envuelve" style={{ gap: 10 }}>
            <Boton variante="exito" onClick={() => void responderSospecha(false)}>
              Mi registro era real
            </Boton>
            <Boton variante="peligro" onClick={() => void responderSospecha(true)}>
              Reconozco que no lo era
            </Boton>
          </div>
        </Dialogo>
      )}

      {castigo && (
        <Dialogo
          titulo="El dios de las mentiras"
          variante="peligro"
          onCerrar={() => setCastigo(null)}
        >
          <div className="centrado">
            <Sprite
              glifo="X"
              tamano="grande"
              color="var(--sangre)"
              className="tiembla"
            />
          </div>
          <p style={{ lineHeight: 1.6, marginTop: 14 }}>{castigo.escena}</p>
          <div className="fila fila--entre" style={{ marginTop: 12 }}>
            <span className="mono-titulo">Experiencia revertida</span>
            <span style={{ color: "var(--sangre)" }}>
              -{castigo.experienciaRevertida} XP
            </span>
          </div>
          <Aviso variante="alerta">
            Cumple {castigo.tareasParaRedencion} tareas honestamente y la marca
            se levanta. Lo que cumpliste de verdad no se borro.
          </Aviso>
        </Dialogo>
      )}
    </div>
  );
}

function Interruptor({
  etiqueta,
  activo,
  onCambio,
}: {
  etiqueta: string;
  activo: boolean;
  onCambio: (valor: boolean) => void;
}) {
  return (
    <div
      className="fila fila--entre"
      style={{
        gap: 12,
        padding: "8px 0",
        borderBottom: "2px solid var(--ceniza-600)",
        marginBottom: 10,
      }}
    >
      <span className="pequeno">{etiqueta}</span>
      <button
        className={`pixel-boton pixel-boton--chico${
          activo ? "" : " pixel-boton--fantasma"
        }`}
        onClick={() => onCambio(!activo)}
        style={{ minWidth: 86 }}
      >
        {activo ? "Activo" : "Apagado"}
      </button>
    </div>
  );
}
