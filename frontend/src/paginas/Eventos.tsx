import { useCallback, useEffect, useState } from "react";
import { ErrorApi, api } from "../api/cliente";
import type { EventoEspecial } from "../api/tipos";
import {
  Aviso,
  Boton,
  Cargando,
  Insignia,
  Panel,
  Sprite,
  Vacio,
} from "../componentes/base";
import { useSesion } from "../estado/SesionContexto";

const ETIQUETA_EFECTO: Record<string, string> = {
  BONO_EXPERIENCIA: "Experiencia extra",
  ENTREGA_ITEM: "Entrega un item",
  RETO_TEMPORAL: "Reto temporal",
};

/**
 * Eventos especiales (epica HE-12): el evento pendiente se puede aceptar o
 * rechazar sin penalizacion, y debajo queda el historial cronologico de todo
 * lo que te ha ocurrido en la ladera.
 */
export function Eventos() {
  const { refrescar } = useSesion();
  const [pendiente, setPendiente] = useState<EventoEspecial | null>(null);
  const [historial, setHistorial] = useState<EventoEspecial[] | null>(null);
  const [mensaje, setMensaje] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const cargar = useCallback(async () => {
    try {
      const [respuesta, lista] = await Promise.all([
        api.get<{ hayEvento: boolean; evento?: EventoEspecial }>(
          "/eventos/pendiente",
        ),
        api.get<EventoEspecial[]>("/eventos/historial"),
      ]);
      setPendiente(respuesta.hayEvento ? (respuesta.evento ?? null) : null);
      setHistorial(lista);
    } catch (e) {
      setError(
        e instanceof ErrorApi ? e.message : "No se pudieron cargar los eventos",
      );
      setHistorial([]);
    }
  }, []);

  useEffect(() => {
    void cargar();
  }, [cargar]);

  const responder = async (participa: boolean) => {
    if (!pendiente) {
      return;
    }
    try {
      const salida = await api.post<{ mensaje: string }>(
        `/eventos/${pendiente.id}/responder`,
        { participa },
      );
      setMensaje(salida.mensaje);
      await Promise.all([cargar(), refrescar()]);
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo responder");
    }
  };

  if (!historial) {
    return <Cargando texto="Revisando la ladera" />;
  }

  return (
    <div className="columna" style={{ gap: 18 }}>
      <h1 className="sin-margen">Eventos de la ladera</h1>

      {error && <Aviso variante="error">{error}</Aviso>}
      {mensaje && <Aviso variante="exito">{mensaje}</Aviso>}

      {pendiente ? (
        <Panel titulo="Algo te esta pasando ahora" variante="brasa">
          <div className="fila" style={{ gap: 16, alignItems: "flex-start" }}>
            <Sprite
              glifo={pendiente.sprite}
              tamano="grande"
              color="var(--violeta)"
              className="flota"
            />
            <div style={{ flex: 1 }}>
              <h3 className="sin-margen">{pendiente.nombre}</h3>
              {pendiente.tipoEfecto && (
                <Insignia variante="violeta">
                  {ETIQUETA_EFECTO[pendiente.tipoEfecto] ?? pendiente.tipoEfecto}
                </Insignia>
              )}
              <p style={{ marginTop: 10 }}>{pendiente.descripcion}</p>
            </div>
          </div>

          <div className="fila fila--envuelve" style={{ gap: 10, marginTop: 14 }}>
            <Boton variante="exito" onClick={() => void responder(true)}>
              Participar
            </Boton>
            <Boton variante="fantasma" onClick={() => void responder(false)}>
              Seguir de largo
            </Boton>
          </div>
          <p className="apagado pequeno" style={{ marginTop: 10 }}>
            Rechazar un evento nunca aplica penalizacion.
          </p>
        </Panel>
      ) : (
        <Panel titulo="Nada fuera de lo normal">
          <p className="apagado sin-margen">
            Por ahora la ladera esta tranquila. Los eventos aparecen solos
            mientras avanzas en la preparacion de un objetivo, con una frecuencia
            maxima controlada para que no se vuelvan rutina.
          </p>
        </Panel>
      )}

      <Panel titulo={`Historial (${historial.length})`}>
        {historial.length === 0 ? (
          <Vacio
            glifo="?"
            titulo="Todavia no te ha pasado nada"
            detalle="Cuando un evento aparezca y respondas, quedara registrado aqui con su resultado."
          />
        ) : (
          <div className="columna" style={{ gap: 10 }}>
            {historial.map((evento) => (
              <div
                key={evento.id}
                className="fila"
                style={{
                  gap: 12,
                  alignItems: "flex-start",
                  border: "3px solid var(--ceniza-500)",
                  borderLeft: `8px solid ${
                    evento.estado === "ACEPTADO"
                      ? "var(--musgo)"
                      : evento.estado === "RECHAZADO"
                        ? "var(--ceniza-300)"
                        : "var(--brasa)"
                  }`,
                  padding: 12,
                  background: "var(--ceniza-900)",
                }}
              >
                <Sprite
                  glifo={evento.sprite}
                  tamano="chico"
                  color="var(--violeta)"
                />
                <div style={{ flex: 1 }}>
                  <div className="fila fila--entre fila--envuelve">
                    <span className="mono-titulo" style={{ fontSize: 9 }}>
                      {evento.nombre}
                    </span>
                    <span className="apagado pequeno">
                      {new Date(evento.fechaAparicion).toLocaleDateString("es-CO")}
                    </span>
                  </div>
                  <p className="pequeno" style={{ margin: "6px 0" }}>
                    {evento.descripcion}
                  </p>
                  {evento.resultado && (
                    <p className="pequeno sin-margen" style={{ color: "var(--musgo)" }}>
                      {evento.resultado}
                    </p>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </Panel>
    </div>
  );
}
