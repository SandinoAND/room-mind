import { useCallback, useEffect, useState } from "react";
import { api } from "../api/cliente";
import type {
  Categoria,
  Estadisticas,
  EventoLineaTiempo,
  HistorialAvatar,
} from "../api/tipos";
import {
  Barra,
  Boton,
  Campo,
  Cargando,
  Insignia,
  Panel,
  Sprite,
  Vacio,
} from "../componentes/base";

/**
 * Seguimiento del progreso (epica HE-06): estadisticas de cumplimiento con
 * filtro por rango de fechas (HU03), linea de tiempo cronologica (HU04) e
 * historial de evolucion del avatar (HE-02-HU05).
 */
export function Progreso() {
  const [estadisticas, setEstadisticas] = useState<Estadisticas | null>(null);
  const [lineaTiempo, setLineaTiempo] = useState<EventoLineaTiempo[]>([]);
  const [historial, setHistorial] = useState<HistorialAvatar[]>([]);
  const [categorias, setCategorias] = useState<Record<string, Categoria>>({});
  const [desde, setDesde] = useState("");
  const [hasta, setHasta] = useState("");

  const cargarEstadisticas = useCallback(async () => {
    const parametros = new URLSearchParams();
    if (desde) {
      parametros.set("desde", desde);
    }
    if (hasta) {
      parametros.set("hasta", hasta);
    }
    const sufijo = parametros.toString() ? `?${parametros.toString()}` : "";
    try {
      setEstadisticas(await api.get<Estadisticas>(`/estadisticas${sufijo}`));
    } catch {
      setEstadisticas(null);
    }
  }, [desde, hasta]);

  useEffect(() => {
    void cargarEstadisticas();
  }, [cargarEstadisticas]);

  useEffect(() => {
    void api
      .get<EventoLineaTiempo[]>("/linea-tiempo")
      .then(setLineaTiempo)
      .catch(() => undefined);
    void api
      .get<HistorialAvatar[]>("/avatares/me/historial")
      .then(setHistorial)
      .catch(() => undefined);
    void api
      .get<Categoria[]>("/catalogos/categorias")
      .then((lista) =>
        setCategorias(Object.fromEntries(lista.map((c) => [c.codigo, c]))),
      )
      .catch(() => undefined);
  }, []);

  if (!estadisticas) {
    return <Cargando texto="Sumando tu avance" />;
  }

  const maximoCategoria = Math.max(
    1,
    ...Object.values(estadisticas.porCategoria),
  );

  return (
    <div className="columna" style={{ gap: 18 }}>
      <h1 className="sin-margen">Tu progreso</h1>

      {/* -------------------------- Estadisticas -------------------------- */}
      <Panel titulo="Objetivos propuestos frente a cumplidos">
        <div
          className="fila fila--envuelve"
          style={{ gap: 12, alignItems: "flex-end", marginBottom: 16 }}
        >
          <div style={{ minWidth: 170 }}>
            <Campo etiqueta="Desde">
              <input
                type="date"
                value={desde}
                onChange={(e) => setDesde(e.target.value)}
              />
            </Campo>
          </div>
          <div style={{ minWidth: 170 }}>
            <Campo etiqueta="Hasta">
              <input
                type="date"
                value={hasta}
                onChange={(e) => setHasta(e.target.value)}
              />
            </Campo>
          </div>
          {(desde || hasta) && (
            <div style={{ marginBottom: 16 }}>
              <Boton
                chico
                variante="fantasma"
                onClick={() => {
                  setDesde("");
                  setHasta("");
                }}
              >
                Quitar filtro
              </Boton>
            </div>
          )}
        </div>

        <div style={{ marginBottom: 18 }}>
          <span className="campo__etiqueta">Porcentaje de cumplimiento</span>
          <Barra
            valor={estadisticas.porcentajeCumplimiento}
            variante="oro"
            texto={`${estadisticas.porcentajeCumplimiento}%`}
            alta
          />
        </div>

        <div className="rejilla rejilla--2" style={{ gap: 12 }}>
          <Metrica
            valor={estadisticas.objetivosPropuestos}
            etiqueta="Propuestos"
            color="var(--hueso)"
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
            valor={estadisticas.objetivosEnCurso}
            etiqueta="En curso"
            color="var(--cielo)"
          />
          <Metrica
            valor={estadisticas.tareasCumplidas}
            etiqueta="Tareas cumplidas"
            color="var(--brasa)"
          />
        </div>
      </Panel>

      {/* ------------------------- Por categoria -------------------------- */}
      {Object.keys(estadisticas.porCategoria).length > 0 && (
        <Panel titulo="Como va cada area de tu vida">
          <div className="columna" style={{ gap: 12 }}>
            {Object.entries(estadisticas.porCategoria).map(([codigo, cantidad]) => {
              const categoria = categorias[codigo];
              return (
                <div key={codigo}>
                  <div className="fila fila--entre" style={{ marginBottom: 4 }}>
                    <span className="pequeno">
                      {categoria?.icono ?? "?"} {categoria?.nombre ?? codigo}
                    </span>
                    <span className="apagado pequeno">
                      {cantidad} objetivo(s)
                    </span>
                  </div>
                  <Barra
                    valor={cantidad}
                    maximo={maximoCategoria}
                    color={categoria?.color}
                  />
                </div>
              );
            })}
          </div>
        </Panel>
      )}

      {/* ------------------------- Linea de tiempo ------------------------ */}
      <Panel titulo="Linea de tiempo">
        {lineaTiempo.length === 0 ? (
          <Vacio
            glifo="%"
            titulo="Tu historia todavia no empieza"
            detalle="Aqui apareceran tus misiones registradas, tus victorias, tus derrotas y tus logros en orden cronologico."
          />
        ) : (
          <div className="columna" style={{ gap: 0 }}>
            {lineaTiempo.map((evento, indice) => (
              <div
                key={`${evento.tipo}-${evento.fecha}-${indice}`}
                className="fila"
                style={{
                  gap: 14,
                  alignItems: "flex-start",
                  paddingBottom: 16,
                  // Linea vertical que une los hitos
                  borderLeft: "4px solid var(--ceniza-500)",
                  marginLeft: 18,
                  paddingLeft: 18,
                }}
              >
                <Sprite
                  glifo={evento.icono}
                  tamano="chico"
                  color={
                    evento.tipo === "VICTORIA"
                      ? "var(--musgo)"
                      : evento.tipo === "DERROTA"
                        ? "var(--sangre)"
                        : evento.tipo === "LOGRO"
                          ? "var(--oro)"
                          : "var(--cielo)"
                  }
                />
                <div style={{ flex: 1 }}>
                  <div className="mono-titulo" style={{ fontSize: 9 }}>
                    {evento.titulo}
                  </div>
                  <div className="pequeno">{evento.detalle}</div>
                  <div className="apagado pequeno">
                    {new Date(evento.fecha).toLocaleString("es-CO")}
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </Panel>

      {/* ---------------------- Evolucion del avatar ---------------------- */}
      {historial.length > 0 && (
        <Panel titulo="Evolucion de tu avatar">
          <div className="columna" style={{ gap: 10 }}>
            {historial.map((hito) => (
              <div
                key={hito.id}
                className="fila fila--entre fila--envuelve"
                style={{
                  gap: 10,
                  border: "3px solid var(--ceniza-500)",
                  borderLeft: "8px solid var(--brasa)",
                  padding: 10,
                  background: "var(--ceniza-900)",
                }}
              >
                <div>
                  <div className="mono-titulo" style={{ fontSize: 9 }}>
                    Nivel {hito.nivel} - {hito.descripcion}
                  </div>
                  <div className="apagado pequeno">
                    Etapa visual {hito.etapaVisual}
                  </div>
                </div>
                <Insignia variante="brasa">
                  {new Date(hito.fecha).toLocaleDateString("es-CO")}
                </Insignia>
              </div>
            ))}
          </div>
        </Panel>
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
