import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { ErrorApi, api } from "../api/cliente";
import type {
  Categoria,
  DetalleObjetivo,
  DificultadPrevista,
  Periodicidad,
  SugerenciaTarea,
} from "../api/tipos";
import {
  Aviso,
  Boton,
  Campo,
  Cargando,
  Insignia,
  Panel,
  Sprite,
} from "../componentes/base";

interface TareaBorrador {
  titulo: string;
  periodicidad: Periodicidad;
  experienciaBase: number;
}

const PERIODICIDADES: Periodicidad[] = ["DIARIA", "SEMANAL", "MENSUAL"];

/**
 * Creacion de una mision en tres pasos (HE-03-HU01, HE-08-HU01, HE-11-HU01 y
 * HE-11-HU02): datos y categoria, plan de tareas con sugerencias editables, y
 * confirmacion con la dificultad calculada automaticamente (HE-03-HU02).
 */
export function NuevoObjetivo() {
  const navegar = useNavigate();

  const [paso, setPaso] = useState(1);
  const [categorias, setCategorias] = useState<Categoria[] | null>(null);
  const [titulo, setTitulo] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [categoria, setCategoria] = useState("");
  const [fechaLimite, setFechaLimite] = useState("");
  const [tareas, setTareas] = useState<TareaBorrador[]>([]);
  const [sugerencias, setSugerencias] = useState<SugerenciaTarea[]>([]);
  const [dificultad, setDificultad] = useState<DificultadPrevista | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [campoError, setCampoError] = useState<string | undefined>();
  const [guardando, setGuardando] = useState(false);

  // Tarea nueva en edicion
  const [nuevoTitulo, setNuevoTitulo] = useState("");
  const [nuevaPeriodicidad, setNuevaPeriodicidad] =
    useState<Periodicidad>("DIARIA");

  useEffect(() => {
    void api
      .get<Categoria[]>("/catalogos/categorias")
      .then(setCategorias)
      .catch(() => setCategorias([]));
  }, []);

  // HE-11-HU02: al elegir categoria se proponen tareas editables.
  useEffect(() => {
    if (!categoria) {
      setSugerencias([]);
      return;
    }
    void api
      .get<SugerenciaTarea[]>(`/objetivos/sugerencias?categoria=${categoria}`)
      .then(setSugerencias)
      .catch(() => setSugerencias([]));
  }, [categoria]);

  // HE-03-HU02: vista previa de la dificultad cada vez que cambia el plan.
  const calcularDificultad = useCallback(async () => {
    if (!categoria || tareas.length === 0) {
      setDificultad(null);
      return;
    }
    try {
      setDificultad(
        await api.post<DificultadPrevista>("/objetivos/dificultad", {
          categoriaCodigo: categoria,
          fechaLimite: fechaLimite || null,
          tareas,
        }),
      );
    } catch {
      setDificultad(null);
    }
  }, [categoria, fechaLimite, tareas]);

  useEffect(() => {
    void calcularDificultad();
  }, [calcularDificultad]);

  if (!categorias) {
    return <Cargando texto="Consultando el catalogo" />;
  }

  const categoriaElegida = categorias.find((c) => c.codigo === categoria);

  const agregarSugerencia = (sugerencia: SugerenciaTarea) => {
    if (tareas.some((t) => t.titulo === sugerencia.titulo)) {
      return;
    }
    setTareas([
      ...tareas,
      {
        titulo: sugerencia.titulo,
        periodicidad: sugerencia.periodicidad,
        experienciaBase: sugerencia.experienciaBase,
      },
    ]);
  };

  const agregarManual = () => {
    if (!nuevoTitulo.trim()) {
      return;
    }
    const experiencia =
      nuevaPeriodicidad === "DIARIA" ? 12 : nuevaPeriodicidad === "SEMANAL" ? 30 : 55;
    setTareas([
      ...tareas,
      {
        titulo: nuevoTitulo.trim(),
        periodicidad: nuevaPeriodicidad,
        experienciaBase: experiencia,
      },
    ]);
    setNuevoTitulo("");
  };

  const quitarTarea = (indice: number) => {
    setTareas(tareas.filter((_, i) => i !== indice));
  };

  const cambiarPeriodicidad = (indice: number, periodicidad: Periodicidad) => {
    setTareas(
      tareas.map((tarea, i) =>
        i === indice ? { ...tarea, periodicidad } : tarea,
      ),
    );
  };

  const puedeAvanzarPaso1 = titulo.trim().length > 0 && categoria !== "" && fechaLimite !== "";

  const crear = async () => {
    setError(null);
    setCampoError(undefined);
    setGuardando(true);
    try {
      const creado = await api.post<DetalleObjetivo>("/objetivos", {
        titulo,
        descripcion,
        categoriaCodigo: categoria,
        fechaLimite,
        tareas,
      });
      navegar(`/objetivos/${creado.id}`);
    } catch (e) {
      if (e instanceof ErrorApi) {
        setError(e.message);
        setCampoError(e.campo);
      } else {
        setError("No se pudo crear la mision");
      }
      setPaso(1);
    } finally {
      setGuardando(false);
    }
  };

  const hoy = new Date();
  const minimo = new Date(hoy.getTime() + 86400000).toISOString().slice(0, 10);

  return (
    <div className="columna" style={{ gap: 18 }}>
      <h1 className="sin-margen">Convertir una meta en enemigo</h1>
      <p className="apagado" style={{ maxWidth: 680 }}>
        Describe tu objetivo, elige su categoria y desglosalo en tareas. El
        sistema calculara la dificultad, generara el enemigo y abrira su
        mazmorra el dia de la fecha limite.
      </p>

      {error && <Aviso variante="error">{error}</Aviso>}

      {/* ------------------------------- Pasos ---------------------------- */}
      <div className="fila fila--envuelve" style={{ gap: 8 }}>
        {[1, 2, 3].map((numero) => (
          <Insignia key={numero} variante={paso === numero ? "brasa" : undefined}>
            Paso {numero}
          </Insignia>
        ))}
      </div>

      {/* ------------------------------ Paso 1 ---------------------------- */}
      {paso === 1 && (
        <Panel titulo="Tu objetivo">
          <Campo
            etiqueta="Que quieres lograr"
            error={campoError === "titulo" ? error : null}
          >
            <input
              value={titulo}
              onChange={(e) => setTitulo(e.target.value)}
              maxLength={150}
              placeholder="Aprobar calculo diferencial"
            />
          </Campo>

          <Campo etiqueta="Describelo con tus palabras">
            <textarea
              value={descripcion}
              onChange={(e) => setDescripcion(e.target.value)}
              maxLength={1000}
              placeholder="Que significa lograrlo y por que te importa"
            />
          </Campo>

          <div style={{ marginBottom: 16 }}>
            <span className="campo__etiqueta">
              Categoria (obligatoria)
            </span>
            <div className="rejilla rejilla--2" style={{ gap: 10 }}>
              {categorias.map((opcion) => (
                <button
                  key={opcion.codigo}
                  onClick={() => setCategoria(opcion.codigo)}
                  style={{
                    textAlign: "left",
                    cursor: "pointer",
                    border: "3px solid",
                    borderColor:
                      categoria === opcion.codigo
                        ? opcion.color
                        : "var(--ceniza-500)",
                    background:
                      categoria === opcion.codigo
                        ? "var(--ceniza-600)"
                        : "var(--ceniza-900)",
                    color: "var(--hueso)",
                    padding: 10,
                    font: "inherit",
                  }}
                >
                  <div className="fila" style={{ gap: 10 }}>
                    <Sprite
                      glifo={opcion.icono}
                      tamano="chico"
                      color={opcion.color}
                    />
                    <div>
                      <div className="mono-titulo" style={{ fontSize: 9 }}>
                        {opcion.nombre}
                      </div>
                      <div className="apagado pequeno">{opcion.descripcion}</div>
                    </div>
                  </div>
                </button>
              ))}
            </div>
            {campoError === "categoriaCodigo" && (
              <span className="campo__error">{error}</span>
            )}
          </div>

          {categoriaElegida && (
            <Aviso variante="info">
              Tu mazmorra sera <strong>{categoriaElegida.ambienteMazmorra}</strong>
              {categoriaElegida.requiereEvidencia
                ? ". Esta categoria exige una nota de evidencia al marcar cada tarea."
                : "."}
            </Aviso>
          )}

          <Campo
            etiqueta="Fecha limite"
            error={campoError === "fechaLimite" ? error : null}
            ayuda="Debe ser posterior a hoy. Ese dia se abre la mazmorra."
          >
            <input
              type="date"
              value={fechaLimite}
              min={minimo}
              onChange={(e) => setFechaLimite(e.target.value)}
            />
          </Campo>

          <Boton
            onClick={() => setPaso(2)}
            deshabilitado={!puedeAvanzarPaso1}
          >
            Siguiente: plan de tareas
          </Boton>
        </Panel>
      )}

      {/* ------------------------------ Paso 2 ---------------------------- */}
      {paso === 2 && (
        <>
          {sugerencias.length > 0 && (
            <Panel titulo="Tareas sugeridas para esta categoria">
              <p className="apagado pequeno">
                Puedes aceptarlas tal cual, cambiarles la periodicidad despues o
                descartarlas.
              </p>
              <div className="columna" style={{ gap: 8 }}>
                {sugerencias.map((sugerencia) => {
                  const yaEsta = tareas.some((t) => t.titulo === sugerencia.titulo);
                  return (
                    <div
                      key={sugerencia.titulo}
                      className="fila fila--entre fila--envuelve"
                      style={{
                        gap: 10,
                        border: "3px solid var(--ceniza-500)",
                        padding: 10,
                        background: "var(--ceniza-900)",
                      }}
                    >
                      <div>
                        <div>{sugerencia.titulo}</div>
                        <div className="apagado pequeno">
                          {sugerencia.periodicidad.toLowerCase()} -{" "}
                          {sugerencia.experienciaBase} XP
                        </div>
                      </div>
                      <Boton
                        chico
                        variante={yaEsta ? "fantasma" : undefined}
                        deshabilitado={yaEsta}
                        onClick={() => agregarSugerencia(sugerencia)}
                      >
                        {yaEsta ? "Agregada" : "Agregar"}
                      </Boton>
                    </div>
                  );
                })}
              </div>
            </Panel>
          )}

          <Panel titulo="Agregar una tarea propia">
            <div className="fila fila--envuelve" style={{ gap: 10, alignItems: "flex-end" }}>
              <div style={{ flex: 1, minWidth: 220 }}>
                <Campo etiqueta="Titulo de la tarea">
                  <input
                    value={nuevoTitulo}
                    onChange={(e) => setNuevoTitulo(e.target.value)}
                    maxLength={200}
                    placeholder="Resolver 10 ejercicios"
                  />
                </Campo>
              </div>
              <div style={{ minWidth: 180 }}>
                <Campo etiqueta="Cada cuanto">
                  <select
                    value={nuevaPeriodicidad}
                    onChange={(e) =>
                      setNuevaPeriodicidad(e.target.value as Periodicidad)
                    }
                  >
                    {PERIODICIDADES.map((periodo) => (
                      <option key={periodo} value={periodo}>
                        {periodo.toLowerCase()}
                      </option>
                    ))}
                  </select>
                </Campo>
              </div>
              <div style={{ marginBottom: 16 }}>
                <Boton onClick={agregarManual}>Agregar</Boton>
              </div>
            </div>
          </Panel>

          <Panel titulo={`Plan de tareas (${tareas.length})`} variante="brasa">
            {tareas.length === 0 ? (
              <p className="apagado">
                Todavia no hay tareas. Debes desglosar el objetivo en al menos
                una para poder crearlo.
              </p>
            ) : (
              <div className="columna" style={{ gap: 8 }}>
                {tareas.map((tarea, indice) => (
                  <div
                    key={`${tarea.titulo}-${indice}`}
                    className="fila fila--entre fila--envuelve"
                    style={{
                      gap: 10,
                      border: "3px solid var(--ceniza-500)",
                      padding: 10,
                      background: "var(--ceniza-900)",
                    }}
                  >
                    <div style={{ flex: 1, minWidth: 200 }}>{tarea.titulo}</div>
                    <select
                      value={tarea.periodicidad}
                      onChange={(e) =>
                        cambiarPeriodicidad(indice, e.target.value as Periodicidad)
                      }
                      style={{ width: 150 }}
                    >
                      {PERIODICIDADES.map((periodo) => (
                        <option key={periodo} value={periodo}>
                          {periodo.toLowerCase()}
                        </option>
                      ))}
                    </select>
                    <Boton
                      chico
                      variante="peligro"
                      onClick={() => quitarTarea(indice)}
                    >
                      Quitar
                    </Boton>
                  </div>
                ))}
              </div>
            )}

            <div className="fila" style={{ gap: 10, marginTop: 16 }}>
              <Boton variante="fantasma" onClick={() => setPaso(1)}>
                Atras
              </Boton>
              <Boton
                onClick={() => setPaso(3)}
                deshabilitado={tareas.length === 0}
              >
                Siguiente: confirmar
              </Boton>
            </div>
          </Panel>
        </>
      )}

      {/* ------------------------------ Paso 3 ---------------------------- */}
      {paso === 3 && (
        <Panel titulo="Confirmar la mision" variante="brasa">
          <h3>{titulo}</h3>
          <p className="apagado">{descripcion || "Sin descripcion."}</p>

          <div className="rejilla rejilla--2" style={{ gap: 12, margin: "16px 0" }}>
            <Dato etiqueta="Categoria" valor={categoriaElegida?.nombre ?? categoria} />
            <Dato etiqueta="Mazmorra" valor={categoriaElegida?.ambienteMazmorra ?? "-"} />
            <Dato etiqueta="Fecha limite" valor={fechaLimite} />
            <Dato etiqueta="Tareas del plan" valor={`${tareas.length}`} />
          </div>

          {dificultad && (
            <div
              style={{
                border: `3px solid ${dificultad.color}`,
                padding: 12,
                marginBottom: 16,
                background: "var(--ceniza-900)",
              }}
            >
              <div className="fila fila--entre">
                <span className="mono-titulo">Dificultad calculada</span>
                <Insignia color={dificultad.color}>{dificultad.nombre}</Insignia>
              </div>
              <p className="apagado pequeno" style={{ marginTop: 8 }}>
                {dificultad.explicacion}
              </p>
              <p className="pequeno sin-margen">
                Multiplicador de experiencia: x{dificultad.multiplicador}
              </p>
            </div>
          )}

          <Aviso variante="alerta">
            Al crear la mision, cada tarea se desplegara en periodos concretos
            hasta la fecha limite. Dejar vencer un periodo reduce tu nivel de
            preparacion.
          </Aviso>

          <div className="fila" style={{ gap: 10 }}>
            <Boton variante="fantasma" onClick={() => setPaso(2)}>
              Atras
            </Boton>
            <Boton onClick={crear} deshabilitado={guardando}>
              {guardando ? "Creando..." : "Que nazca el enemigo"}
            </Boton>
          </div>
        </Panel>
      )}
    </div>
  );
}

function Dato({ etiqueta, valor }: { etiqueta: string; valor: string }) {
  return (
    <div
      style={{
        border: "3px solid var(--ceniza-500)",
        padding: "8px 10px",
        background: "var(--ceniza-900)",
      }}
    >
      <div className="apagado pequeno">{etiqueta}</div>
      <div>{valor}</div>
    </div>
  );
}
