import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { CalendarioMisiones } from "./CalendarioMisiones";
import { ErrorApi, api } from "../api/cliente";
import type { Categoria, EstadoObjetivo, ResumenObjetivo } from "../api/tipos";
import {
  Aviso,
  Barra,
  Boton,
  Cargando,
  Insignia,
  Panel,
  Vacio,
} from "../componentes/base";

const ESTADOS: Array<{ valor: EstadoObjetivo | ""; etiqueta: string }> = [
  { valor: "", etiqueta: "Todas" },
  { valor: "PREPARACION", etiqueta: "En preparación" },
  { valor: "MAZMORRA_DISPONIBLE", etiqueta: "Mazmorra abierta" },
  { valor: "SUPERADO", etiqueta: "Superadas" },
  { valor: "FALLIDO", etiqueta: "Fallidas" },
];

/**
 * Listado de misiones con filtros por estado (HE-03-HU07) y por categoria
 * (HE-11-HU04).
 */
export function Objetivos() {
  const [objetivos, setObjetivos] = useState<ResumenObjetivo[] | null>(null);
  const [categorias, setCategorias] = useState<Categoria[]>([]);
  const [estado, setEstado] = useState<EstadoObjetivo | "">("");
  const [categoria, setCategoria] = useState("");
  const [error, setError] = useState<string | null>(null);

  const cargar = useCallback(async () => {
    setError(null);
    const parametros = new URLSearchParams();
    if (estado) {
      parametros.set("estado", estado);
    }
    if (categoria) {
      parametros.set("categoria", categoria);
    }
    const sufijo = parametros.toString() ? `?${parametros.toString()}` : "";
    try {
      setObjetivos(await api.get<ResumenObjetivo[]>(`/objetivos${sufijo}`));
    } catch (e) {
      setError(
        e instanceof ErrorApi ? e.message : "No se pudieron cargar las misiones",
      );
    }
  }, [estado, categoria]);

  useEffect(() => {
    void api
      .get<Categoria[]>("/catalogos/categorias")
      .then(setCategorias)
      .catch(() => undefined);
  }, []);

  useEffect(() => {
    void cargar();
  }, [cargar]);

  return (
    <div className="columna" style={{ gap: 18 }}>
      <div className="fila fila--entre fila--envuelve">
        <h1 className="sin-margen">Tus misiones</h1>
        <Link to="/objetivos/nuevo">
          <Boton>Nueva misión</Boton>
        </Link>
      </div>

      {error && <Aviso variante="error">{error}</Aviso>}

      <CalendarioMisiones />

      <Panel titulo="Filtros">
        <div style={{ marginBottom: 14 }}>
          <span className="campo__etiqueta">Estado</span>
          <div className="fila fila--envuelve" style={{ gap: 6 }}>
            {ESTADOS.map((opcion) => (
              <button
                key={opcion.valor || "todas"}
                className={`pixel-boton pixel-boton--chico${
                  estado === opcion.valor ? "" : " pixel-boton--fantasma"
                }`}
                onClick={() => setEstado(opcion.valor)}
              >
                {opcion.etiqueta}
              </button>
            ))}
          </div>
        </div>
        <div>
          <span className="campo__etiqueta">Categoría</span>
          <div className="fila fila--envuelve" style={{ gap: 6 }}>
            <button
              className={`pixel-boton pixel-boton--chico${
                categoria === "" ? "" : " pixel-boton--fantasma"
              }`}
              onClick={() => setCategoria("")}
            >
              Todas
            </button>
            {categorias.map((opcion) => (
              <button
                key={opcion.codigo}
                className={`pixel-boton pixel-boton--chico${
                  categoria === opcion.codigo ? "" : " pixel-boton--fantasma"
                }`}
                onClick={() => setCategoria(opcion.codigo)}
              >
                {opcion.icono} {opcion.nombre}
              </button>
            ))}
          </div>
        </div>
      </Panel>

      {!objetivos ? (
        <Cargando texto="Buscando enemigos" />
      ) : objetivos.length === 0 ? (
        <Panel>
          <Vacio
            glifo="X"
            titulo="No hay misiones con ese filtro"
            detalle="Cambia los filtros o registra una meta nueva para que nazca su enemigo."
            accion={
              <Link to="/objetivos/nuevo">
                <Boton>Crear misión</Boton>
              </Link>
            }
          />
        </Panel>
      ) : (
        <div className="rejilla rejilla--2">
          {objetivos.map((objetivo) => (
            <Panel key={objetivo.id}>
              <div className="fila fila--entre" style={{ marginBottom: 10 }}>
                <Insignia color={objetivo.categoriaColor}>
                  {objetivo.categoriaIcono} {objetivo.categoriaNombre}
                </Insignia>
                <Insignia color={objetivo.dificultadColor}>
                  {objetivo.dificultadNombre}
                </Insignia>
              </div>

              <h3 className="sin-margen" style={{ fontSize: 12 }}>
                {objetivo.titulo}
              </h3>
              <p className="apagado pequeno">{objetivo.enemigoNombre}</p>
              <p className="pequeno" style={{ marginBottom: 12 }}>
                {objetivo.ambienteMazmorra}
              </p>

              <Barra
                valor={objetivo.progreso}
                variante="preparacion"
                texto={`${objetivo.tareasCumplidas}/${objetivo.tareasTotales} tareas`}
              />

              <div
                className="fila fila--entre fila--envuelve pequeno"
                style={{ marginTop: 10, gap: 8 }}
              >
                <Insignia
                  variante={
                    objetivo.estado === "SUPERADO"
                      ? "musgo"
                      : objetivo.estado === "FALLIDO"
                        ? "sangre"
                        : objetivo.estado === "MAZMORRA_DISPONIBLE"
                          ? "brasa"
                          : "cielo"
                  }
                >
                  {objetivo.estadoEtiqueta}
                </Insignia>
                <span
                  className={objetivo.proximoAVencer ? "parpadea" : "apagado"}
                  style={{
                    color: objetivo.proximoAVencer ? "var(--sangre)" : undefined,
                  }}
                >
                  {objetivo.estado === "PREPARACION"
                    ? objetivo.diasRestantes >= 0
                      ? `Vence en ${objetivo.diasRestantes} dia(s)`
                      : "Plazo vencido"
                    : `Limite ${objetivo.fechaLimite}`}
                </span>
              </div>

              <div className="fila" style={{ gap: 8, marginTop: 14 }}>
                <Link to={`/objetivos/${objetivo.id}`}>
                  <Boton chico variante="fantasma">
                    Ver detalle
                  </Boton>
                </Link>
                {objetivo.estado === "MAZMORRA_DISPONIBLE" && (
                  <Link to={`/mazmorra/${objetivo.id}`}>
                    <Boton chico>Entrar a la mazmorra</Boton>
                  </Link>
                )}
              </div>
            </Panel>
          ))}
        </div>
      )}
    </div>
  );
}
