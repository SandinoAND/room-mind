import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../api/cliente";
import type { Categoria, PuntoMapa } from "../api/tipos";
import {
  Boton,
  Cargando,
  Insignia,
  Panel,
  Sprite,
  Vacio,
} from "../componentes/base";

/**
 * Mapa del mundo con un icono por cada mision activa (HE-04-HU03).
 * Las coordenadas son relativas, no geograficas: el mapa es una rejilla de
 * terreno dibujada con bloques.
 */
export function Mapa() {
  const [puntos, setPuntos] = useState<PuntoMapa[] | null>(null);
  const [categorias, setCategorias] = useState<Record<string, Categoria>>({});
  const [seleccionado, setSeleccionado] = useState<PuntoMapa | null>(null);

  useEffect(() => {
    void api.get<PuntoMapa[]>("/narrativa/mapa").then(setPuntos).catch(() => setPuntos([]));
    void api
      .get<Categoria[]>("/catalogos/categorias")
      .then((lista) =>
        setCategorias(
          Object.fromEntries(lista.map((categoria) => [categoria.codigo, categoria])),
        ),
      )
      .catch(() => undefined);
  }, []);

  if (!puntos) {
    return <Cargando texto="Desplegando el mapa" />;
  }

  return (
    <div className="columna" style={{ gap: 18 }}>
      <h1 className="sin-margen">Mapa del mundo</h1>
      <p className="apagado">
        Cada marca es un enemigo que todavía te espera. Toca una para ver de que
        misión se trata.
      </p>

      {puntos.length === 0 ? (
        <Panel>
          <Vacio
            glifo="m"
            titulo="El mapa esta vacío"
            detalle="Cuando registres una meta aparecerá aquí su enemigo, ubicado segun su categoría."
            accion={
              <Link to="/objetivos/nuevo">
                <Boton>Registrar un objetivo</Boton>
              </Link>
            }
          />
        </Panel>
      ) : (
        <Panel titulo="Territorio de las cenizas">
          <div
            style={{
              position: "relative",
              width: "100%",
              aspectRatio: "16 / 10",
              minHeight: 320,
              border: "4px solid var(--ceniza-500)",
              background: "var(--ceniza-900)",
              // Rejilla de terreno en bloques, al estilo de un mapa de 8 bits
              backgroundImage:
                "repeating-linear-gradient(0deg, var(--ceniza-800) 0 2px, transparent 2px 32px), repeating-linear-gradient(90deg, var(--ceniza-800) 0 2px, transparent 2px 32px)",
              overflow: "hidden",
            }}
          >
            {/* Relieve de fondo: la montana al centro y el mar abajo */}
            <div
              style={{
                position: "absolute",
                left: "50%",
                top: "8%",
                transform: "translateX(-50%)",
                width: 0,
                height: 0,
                borderLeft: "120px solid transparent",
                borderRight: "120px solid transparent",
                borderBottom: "190px solid var(--ceniza-700)",
                opacity: 0.8,
              }}
            />
            <div
              style={{
                position: "absolute",
                inset: "auto 0 0 0",
                height: "22%",
                background: "var(--ceniza-700)",
                opacity: 0.55,
                backgroundImage:
                  "repeating-linear-gradient(90deg, var(--ceniza-600) 0 6px, transparent 6px 16px)",
              }}
            />

            {puntos.map((punto) => {
              const categoria = categorias[punto.categoriaCodigo];
              return (
                <button
                  key={punto.objetivoId}
                  onClick={() => setSeleccionado(punto)}
                  title={punto.titulo}
                  style={{
                    position: "absolute",
                    left: `${punto.x}%`,
                    top: `${punto.y}%`,
                    transform: "translate(-50%, -50%)",
                    background: "transparent",
                    border: "none",
                    padding: 0,
                    cursor: "pointer",
                  }}
                >
                  <Sprite
                    glifo={categoria?.icono ?? "X"}
                    color={
                      punto.estado === "MAZMORRA_DISPONIBLE"
                        ? "var(--sangre)"
                        : (categoria?.color ?? "var(--brasa)")
                    }
                    className={
                      punto.estado === "MAZMORRA_DISPONIBLE" ? "parpadea" : "flota"
                    }
                  />
                </button>
              );
            })}
          </div>

          <div className="fila fila--envuelve" style={{ gap: 8, marginTop: 14 }}>
            {Object.values(categorias).map((categoria) => (
              <Insignia key={categoria.codigo} color={categoria.color}>
                {categoria.icono} {categoria.nombre}
              </Insignia>
            ))}
          </div>
        </Panel>
      )}

      {seleccionado && (
        <Panel titulo="Misión seleccionada" variante="brasa">
          <h3 className="sin-margen">{seleccionado.titulo}</h3>
          <p className="apagado pequeno">
            {seleccionado.enemigo} - {seleccionado.ambiente}
          </p>
          <div className="fila" style={{ gap: 10, marginTop: 12 }}>
            <Link to={`/objetivos/${seleccionado.objetivoId}`}>
              <Boton chico>Ver detalle</Boton>
            </Link>
            {seleccionado.estado === "MAZMORRA_DISPONIBLE" && (
              <Link to={`/mazmorra/${seleccionado.objetivoId}`}>
                <Boton chico variante="peligro">
                  Entrar a la mazmorra
                </Boton>
              </Link>
            )}
            <Boton chico variante="fantasma" onClick={() => setSeleccionado(null)}>
              Cerrar
            </Boton>
          </div>
        </Panel>
      )}
    </div>
  );
}
