import type { CSSProperties } from "react";
import { useCallback, useEffect, useState } from "react";
import { ErrorApi, api } from "../api/cliente";
import type { ItemInventario, Logro } from "../api/tipos";
import {
  Aviso,
  Boton,
  Cargando,
  Insignia,
  Panel,
  Sprite,
  Vacio,
} from "../componentes/base";

const COLOR_RAREZA: Record<string, string> = {
  COMUN: "var(--hueso-apagado)",
  RARO: "var(--cielo)",
  EPICO: "var(--violeta)",
  LEGENDARIO: "var(--oro)",
};

/**
 * Inventario de recompensas (HE-05-HU04) y vitrina de logros (HE-05-HU06).
 * Los items equipados suman su bono a la resolucion de la mazmorra.
 */
export function Inventario() {
  const [items, setItems] = useState<ItemInventario[] | null>(null);
  const [logros, setLogros] = useState<Logro[]>([]);
  const [error, setError] = useState<string | null>(null);

  const cargar = useCallback(async () => {
    try {
      const [inventario, insignias] = await Promise.all([
        api.get<ItemInventario[]>("/inventario"),
        api.get<Logro[]>("/logros"),
      ]);
      setItems(inventario);
      setLogros(insignias);
    } catch (e) {
      setError(
        e instanceof ErrorApi ? e.message : "No se pudo cargar el inventario",
      );
    }
  }, []);

  useEffect(() => {
    void cargar();
  }, [cargar]);

  const equipar = async (id: number) => {
    try {
      await api.patch(`/inventario/${id}/equipar`);
      await cargar();
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo equipar el ítem");
    }
  };

  if (!items) {
    return <Cargando texto="Abriendo el morral" />;
  }

  const bonoTotal = items
    .filter((item) => item.equipado)
    .reduce((suma, item) => suma + item.bonoMazmorra, 0);

  const desbloqueados = logros.filter((logro) => logro.desbloqueado);

  return (
    <div className="columna" style={{ gap: 18 }}>
      <div className="fila fila--entre fila--envuelve">
        <h1 className="sin-margen">Inventario</h1>
        <Insignia variante="brasa">Bono de equipo +{bonoTotal}</Insignia>
      </div>

      {error && <Aviso variante="error">{error}</Aviso>}

      <Panel titulo={`Ítems (${items.length})`}>
        {items.length === 0 ? (
          <Vacio
            glifo="="
            titulo="Todavía no tienes nada"
            detalle="Los ítems llegan al cumplir hitos de tareas, al vencer mazmorras, de manos de los personajes del refugio o por eventos especiales."
          />
        ) : (
          <>
            <p className="apagado pequeno">
              Equipa los ítems antes de entrar a una mazmorra: su bono cuenta en
              la resolución del enfrentamiento.
            </p>
            <div className="rejilla rejilla--2">
              {items.map((item) => (
                <div
                  key={item.id}
                  className="inventario__item"
                  data-equipado={item.equipado}
                  style={{
                    "--rareza": COLOR_RAREZA[item.rareza] ?? "var(--hueso-apagado)",
                    border: `3px solid ${
                      item.equipado
                        ? "var(--brasa)"
                        : (COLOR_RAREZA[item.rareza] ?? "var(--ceniza-500)")
                    }`,
                    padding: 12,
                    display: "flex",
                    flexDirection: "column",
                    gap: 10,
                  } as CSSProperties}
                >
                  <div className="fila" style={{ gap: 12 }}>
                    <Sprite
                      glifo={item.icono}
                      color={COLOR_RAREZA[item.rareza] ?? "var(--hueso)"}
                    />
                    <div style={{ flex: 1 }}>
                      <div className="mono-titulo" style={{ fontSize: 9 }}>
                        {item.nombre}
                        {item.cantidad > 1 ? ` x${item.cantidad}` : ""}
                      </div>
                      <div
                        className="pequeno"
                        style={{ color: COLOR_RAREZA[item.rareza] }}
                      >
                        {item.rareza.toLowerCase()} - {item.tipo.toLowerCase()}
                      </div>
                    </div>
                  </div>

                  <p className="pequeno sin-margen">{item.descripcion}</p>

                  <div className="fila fila--entre fila--envuelve" style={{ gap: 8 }}>
                    <span className="apagado pequeno">
                      {item.detalleOrigen}
                    </span>
                    <Insignia variante="cielo">+{item.bonoMazmorra}</Insignia>
                  </div>

                  <Boton
                    chico
                    variante={item.equipado ? "fantasma" : undefined}
                    onClick={() => void equipar(item.id)}
                  >
                    {item.equipado ? "Quitar del equipo" : "Equipar"}
                  </Boton>
                </div>
              ))}
            </div>
          </>
        )}
      </Panel>

      <Panel titulo={`Insignias (${desbloqueados.length}/${logros.length})`}>
        <div className="rejilla rejilla--3">
          {logros.map((logro) => (
            <div
              key={logro.codigo}
              style={{
                border: `3px solid ${
                  logro.desbloqueado ? "var(--oro)" : "var(--ceniza-500)"
                }`,
                background: "var(--ceniza-900)",
                padding: 12,
                opacity: logro.desbloqueado ? 1 : 0.45,
              }}
            >
              <div className="fila" style={{ gap: 10 }}>
                <Sprite
                  glifo={logro.desbloqueado ? logro.icono : "?"}
                  tamano="chico"
                  color={logro.desbloqueado ? "var(--oro)" : "var(--ceniza-300)"}
                />
                <div>
                  <div className="mono-titulo" style={{ fontSize: 8 }}>
                    {logro.nombre}
                  </div>
                  <div className="apagado pequeno">{logro.descripcion}</div>
                  {logro.fechaDesbloqueo && (
                    <div className="pequeno" style={{ color: "var(--oro)" }}>
                      {new Date(logro.fechaDesbloqueo).toLocaleDateString("es-CO")}
                    </div>
                  )}
                </div>
              </div>
            </div>
          ))}
        </div>
      </Panel>
    </div>
  );
}
