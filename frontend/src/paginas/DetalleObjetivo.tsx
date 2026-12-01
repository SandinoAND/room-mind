import { useCallback, useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { ErrorApi, api } from "../api/cliente";
import type {
  DetalleObjetivo as Detalle,
  Periodicidad,
  Preparacion,
  Tarea,
} from "../api/tipos";
import {
  Aviso,
  Barra,
  Boton,
  Campo,
  Cargando,
  Dialogo,
  Insignia,
  Panel,
  Sprite,
} from "../componentes/base";
import { CompletarTarea } from "../componentes/CompletarTarea";
import { useSesion } from "../estado/SesionContexto";

/**
 * Detalle de una mision: biografia del enemigo (HE-04-HU04), plan de tareas
 * (HE-03-HU05), estado de preparacion y dificultad estimada (HE-08-HU03),
 * edicion (HE-03-HU03), eliminacion (HE-03-HU04) e historial de intentos.
 */
export function DetalleObjetivo() {
  const { id } = useParams<{ id: string }>();
  const navegar = useNavigate();
  const { refrescar } = useSesion();

  const [detalle, setDetalle] = useState<Detalle | null>(null);
  const [preparacion, setPreparacion] = useState<Preparacion | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [tareaActiva, setTareaActiva] = useState<Tarea | null>(null);
  const [editando, setEditando] = useState(false);
  const [confirmarBorrado, setConfirmarBorrado] = useState(false);
  const [reintentando, setReintentando] = useState(false);

  // Formularios
  const [titulo, setTitulo] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [fechaLimite, setFechaLimite] = useState("");
  const [nuevaTarea, setNuevaTarea] = useState("");
  const [nuevaPeriodicidad, setNuevaPeriodicidad] = useState<Periodicidad>("DIARIA");
  const [nuevoPlazo, setNuevoPlazo] = useState("");

  const cargar = useCallback(async () => {
    if (!id) {
      return;
    }
    try {
      const [datos, estado] = await Promise.all([
        api.get<Detalle>(`/objetivos/${id}`),
        api.get<Preparacion>(`/objetivos/${id}/preparacion`),
      ]);
      setDetalle(datos);
      setPreparacion(estado);
      setTitulo(datos.titulo);
      setDescripcion(datos.descripcion);
      setFechaLimite(datos.fechaLimite);
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo cargar la misión");
    }
  }, [id]);

  useEffect(() => {
    void cargar();
  }, [cargar]);

  if (error) {
    return <Aviso variante="error">{error}</Aviso>;
  }
  if (!detalle || !preparacion) {
    return <Cargando texto="Abriendo el expediente" />;
  }

  const guardarEdicion = async () => {
    try {
      await api.put(`/objetivos/${detalle.id}`, { titulo, descripcion, fechaLimite });
      setEditando(false);
      await cargar();
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo editar");
    }
  };

  const eliminar = async () => {
    try {
      await api.del(`/objetivos/${detalle.id}`);
      navegar("/objetivos");
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo eliminar");
    }
  };

  const agregarTarea = async () => {
    if (!nuevaTarea.trim()) {
      return;
    }
    try {
      await api.post(`/objetivos/${detalle.id}/tareas`, {
        titulo: nuevaTarea,
        periodicidad: nuevaPeriodicidad,
      });
      setNuevaTarea("");
      await cargar();
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo agregar la tarea");
    }
  };

  const quitarTarea = async (tareaId: number) => {
    try {
      await api.del(`/objetivos/${detalle.id}/tareas/${tareaId}`);
      await cargar();
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo quitar la tarea");
    }
  };

  const reintentar = async () => {
    try {
      await api.post(`/objetivos/${detalle.id}/reintento`, {
        fechaLimite: nuevoPlazo,
      });
      setReintentando(false);
      await cargar();
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo reintentar");
    }
  };

  const tareasPendientes = detalle.tareas.filter((t) => t.estado === "PENDIENTE");
  const tareasHoy = tareasPendientes.filter((t) => t.esDeHoy);
  const otrasPendientes = tareasPendientes
    .filter((t) => !t.esDeHoy)
    .sort((a, b) => a.periodoInicio.localeCompare(b.periodoInicio));
  const tareasCumplidas = detalle.tareas.filter((t) => t.estado === "CUMPLIDA");
  const tareasIncumplidas = detalle.tareas.filter((t) => t.estado === "INCUMPLIDA");
  const minimo = new Date(Date.now() + 86400000).toISOString().slice(0, 10);

  return (
    <div className="columna" style={{ gap: 18 }}>
      {/* --------------------------- Cabecera ----------------------------- */}
      <Panel variante="brasa">
        <div className="fila fila--entre fila--envuelve" style={{ gap: 12 }}>
          <div style={{ flex: 1, minWidth: 260 }}>
            <div className="fila fila--envuelve" style={{ gap: 8, marginBottom: 10 }}>
              <Insignia color={detalle.categoriaColor}>
                {detalle.categoriaIcono} {detalle.categoriaNombre}
              </Insignia>
              <Insignia color={detalle.dificultadColor}>
                {detalle.dificultadNombre}
              </Insignia>
              <Insignia
                variante={
                  detalle.estado === "SUPERADO"
                    ? "musgo"
                    : detalle.estado === "FALLIDO"
                      ? "sangre"
                      : detalle.estado === "MAZMORRA_DISPONIBLE"
                        ? "brasa"
                        : "cielo"
                }
              >
                {detalle.estadoEtiqueta}
              </Insignia>
            </div>
            <h1 className="sin-margen">{detalle.titulo}</h1>
            <p className="apagado">{detalle.descripcion || "Sin descripción."}</p>
          </div>

          <div className="columna" style={{ gap: 8 }}>
            {detalle.estado === "MAZMORRA_DISPONIBLE" && (
              <Link to={`/mazmorra/${detalle.id}`}>
                <Boton bloque>Entrar a la mazmorra</Boton>
              </Link>
            )}
            {detalle.estado === "FALLIDO" && (
              <Boton onClick={() => setReintentando(true)}>Reintentar</Boton>
            )}
            {(detalle.estado === "PREPARACION" ||
              detalle.estado === "MAZMORRA_DISPONIBLE") && (
              <Boton variante="fantasma" chico onClick={() => setEditando(true)}>
                Editar
              </Boton>
            )}
            <Boton
              variante="peligro"
              chico
              onClick={() => setConfirmarBorrado(true)}
            >
              Eliminar
            </Boton>
          </div>
        </div>
      </Panel>

      <div
        style={{
          display: "grid",
          gap: 18,
          gridTemplateColumns: "repeat(auto-fit, minmax(300px, 1fr))",
        }}
      >
        {/* --------------------------- Enemigo --------------------------- */}
        <Panel titulo="El enemigo">
          <div className="fila" style={{ gap: 14, alignItems: "flex-start" }}>
            <Sprite
              glifo={detalle.categoriaIcono}
              tamano="grande"
              color={detalle.categoriaColor}
            />
            <div>
              <h3 className="sin-margen" style={{ fontSize: 12 }}>
                {detalle.enemigoNombre}
              </h3>
              <div className="apagado pequeno" style={{ marginBottom: 10 }}>
                {detalle.ambienteMazmorra}
              </div>
            </div>
          </div>
          <p style={{ marginTop: 12 }}>{detalle.enemigoBiografia}</p>
        </Panel>

        {/* -------------------------- Preparacion ------------------------ */}
        <Panel titulo="Nivel de preparación">
          <Barra
            valor={preparacion.nivelPreparacion}
            variante="preparacion"
            texto={`${preparacion.nivelPreparacion}/100`}
            alta
          />
          <div className="rejilla rejilla--2" style={{ gap: 10, marginTop: 14 }}>
            <Dato
              etiqueta="Tareas cumplidas"
              valor={`${preparacion.tareasCumplidas}/${preparacion.tareasTotales}`}
            />
            <Dato
              etiqueta="Tareas perdidas"
              valor={`${preparacion.tareasIncumplidas}`}
            />
            <Dato
              etiqueta="Dificultad estimada"
              valor={`${preparacion.dificultadEstimada}/100`}
            />
            <Dato
              etiqueta="Días restantes"
              valor={
                preparacion.diasRestantes >= 0
                  ? `${preparacion.diasRestantes}`
                  : "vencido"
              }
            />
          </div>
          <Aviso variante="info">{preparacion.pronostico}</Aviso>
          <p className="apagado pequeno sin-margen">{preparacion.explicacion}</p>
        </Panel>
      </div>

      {/* ---------------------------- Tareas ------------------------------ */}
      <Panel titulo="Plan de tareas">
        {detalle.estado === "PREPARACION" && (
          <div
            className="fila fila--envuelve"
            style={{ gap: 10, alignItems: "flex-end", marginBottom: 16 }}
          >
            <div style={{ flex: 1, minWidth: 200 }}>
              <Campo etiqueta="Agregar una sub-mision">
                <input
                  value={nuevaTarea}
                  onChange={(e) => setNuevaTarea(e.target.value)}
                  maxLength={200}
                  placeholder="Nueva tarea del plan"
                />
              </Campo>
            </div>
            <div style={{ minWidth: 160 }}>
              <Campo etiqueta="Periodicidad">
                <select
                  value={nuevaPeriodicidad}
                  onChange={(e) =>
                    setNuevaPeriodicidad(e.target.value as Periodicidad)
                  }
                >
                  <option value="DIARIA">diaria</option>
                  <option value="SEMANAL">semanal</option>
                  <option value="MENSUAL">mensual</option>
                </select>
              </Campo>
            </div>
            <div style={{ marginBottom: 16 }}>
              <Boton onClick={agregarTarea}>Agregar</Boton>
            </div>
          </div>
        )}

        {tareasHoy.length === 0 && (
          <p className="apagado">No tienes tareas pendientes para hoy.</p>
        )}
        <GrupoTareas
          titulo="Para hoy"
          tareas={tareasHoy}
          color="var(--cielo)"
          onCumplir={
            detalle.estado === "PREPARACION" ? setTareaActiva : undefined
          }
          onQuitar={detalle.estado === "PREPARACION" ? quitarTarea : undefined}
        />
        {otrasPendientes.length > 0 && (
          <details style={{ marginTop: 12 }}>
            <summary style={{ cursor: "pointer" }}>
              Ver calendario de tareas
            </summary>
            <CalendarioTareas tareas={otrasPendientes}
              onQuitar={detalle.estado === "PREPARACION" ? quitarTarea : undefined}
            />
          </details>
        )}
        {tareasCumplidas.length + tareasIncumplidas.length > 0 && (
          <details style={{ marginTop: 12 }}>
            <summary style={{ cursor: "pointer" }}>Ver historial de tareas</summary>
            <GrupoTareas
              titulo="Cumplidas"
              tareas={tareasCumplidas}
              color="var(--musgo)"
            />
            <GrupoTareas
              titulo="Perdidas"
              tareas={tareasIncumplidas}
              color="var(--sangre)"
            />
          </details>
        )}
      </Panel>

      {/* ------------------------- Historial ----------------------------- */}
      {detalle.intentos.length > 0 && (
        <Panel titulo={`Historial de intentos (${detalle.intentos.length})`}>
          <div className="columna" style={{ gap: 10 }}>
            {detalle.intentos.map((intento) => (
              <div
                key={intento.id}
                style={{
                  border: `3px solid ${
                    intento.resultado === "VICTORIA"
                      ? "var(--musgo)"
                      : "var(--sangre)"
                  }`,
                  padding: 12,
                  background: "var(--ceniza-900)",
                }}
              >
                <div className="fila fila--entre fila--envuelve">
                  <span className="mono-titulo">
                    Intento {intento.numero} -{" "}
                    {intento.resultado === "VICTORIA" ? "Victoria" : "Derrota"}
                  </span>
                  <span className="apagado pequeno">
                    {new Date(intento.fechaResolucion).toLocaleDateString("es-CO")}
                  </span>
                </div>
                <p className="pequeno" style={{ margin: "8px 0" }}>
                  {intento.etapasSuperadas}/{intento.etapasTotales} etapas
                  superadas.{" "}
                  {intento.resultado === "VICTORIA"
                    ? `Ganaste ${intento.experienciaOtorgada} XP.`
                    : `Perdiste ${intento.experienciaPerdida} XP.`}
                </p>
                <p className="apagado pequeno sin-margen">
                  {intento.explicacion}
                </p>
              </div>
            ))}
          </div>
        </Panel>
      )}

      {/* ---------------------------- Dialogos --------------------------- */}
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

      {editando && (
        <Dialogo titulo="Editar la misión" onCerrar={() => setEditando(false)}>
          <Campo etiqueta="Titulo">
            <input value={titulo} onChange={(e) => setTitulo(e.target.value)} />
          </Campo>
          <Campo etiqueta="Descripción">
            <textarea
              value={descripcion}
              onChange={(e) => setDescripcion(e.target.value)}
            />
          </Campo>
          <Campo
            etiqueta="Fecha límite"
            ayuda="El progreso ya registrado no se altera al editar."
          >
            <input
              type="date"
              value={fechaLimite}
              min={minimo}
              onChange={(e) => setFechaLimite(e.target.value)}
            />
          </Campo>
          <Boton onClick={guardarEdicion}>Guardar cambios</Boton>
        </Dialogo>
      )}

      {confirmarBorrado && (
        <Dialogo
          titulo="Eliminar la misión"
          variante="peligro"
          onCerrar={() => setConfirmarBorrado(false)}
        >
          <p>
            Vas a eliminar <strong>{detalle.titulo}</strong>. No se otorgan
            recompensas y no se afectan tus estadísticas de progreso.
          </p>
          <div className="fila" style={{ gap: 10 }}>
            <Boton variante="peligro" onClick={eliminar}>
              Si, eliminar
            </Boton>
            <Boton variante="fantasma" onClick={() => setConfirmarBorrado(false)}>
              Cancelar
            </Boton>
          </div>
        </Dialogo>
      )}

      {reintentando && (
        <Dialogo
          titulo="Reintentar la mazmorra"
          onCerrar={() => setReintentando(false)}
        >
          <p>
            Se abrira un nuevo ciclo de preparación. Se conserva el registro de
            tus intentos anteriores y las tareas que ya habias cumplido; las
            perdidas vuelven a estar pendientes.
          </p>
          <Campo etiqueta="Nueva fecha límite">
            <input
              type="date"
              value={nuevoPlazo}
              min={minimo}
              onChange={(e) => setNuevoPlazo(e.target.value)}
            />
          </Campo>
          <Boton onClick={reintentar} deshabilitado={!nuevoPlazo}>
            Abrir nuevo plazo
          </Boton>
        </Dialogo>
      )}
    </div>
  );
}

function GrupoTareas({
  titulo,
  tareas,
  color,
  onCumplir,
  onQuitar,
}: {
  titulo: string;
  tareas: Tarea[];
  color: string;
  onCumplir?: (tarea: Tarea) => void;
  onQuitar?: (id: number) => void;
}) {
  if (tareas.length === 0) {
    return null;
  }
  return (
    <div style={{ marginBottom: 18 }}>
      <h4 style={{ color }}>
        {titulo} ({tareas.length})
      </h4>
      <div className="columna" style={{ gap: 8 }}>
        {tareas.map((tarea) => (
          <div
            key={tarea.id}
            className="fila fila--entre fila--envuelve"
            style={{
              gap: 10,
              border: "3px solid var(--ceniza-500)",
              borderLeft: `8px solid ${color}`,
              padding: 10,
              background: "var(--ceniza-900)",
            }}
          >
            <div style={{ flex: 1, minWidth: 200 }}>
              <div>{tarea.titulo}</div>
              <div className="apagado pequeno">
                {tarea.periodicidad.toLowerCase()} - periodo{" "}
                {tarea.periodoInicio} a {tarea.periodoFin} -{" "}
                {tarea.experienciaBase} XP
                {tarea.evidencia ? ` - nota: ${tarea.evidencia}` : ""}
              </div>
            </div>
            {tarea.imagenEvidencia && (
              <details>
                <summary>Ver evidencia</summary>
                <img src={tarea.imagenEvidencia} alt="Evidencia de cumplimiento" loading="lazy" style={{ maxWidth: "100%", maxHeight: 200 }} />
              </details>
            )}
            <div className="fila" style={{ gap: 8 }}>
              {tarea.esDeHoy && onCumplir && (
                <Boton chico variante="exito" onClick={() => onCumplir(tarea)}>
                  Cumplir
                </Boton>
              )}
              {!tarea.esDeHoy && tarea.estado === "PENDIENTE" && (
                <span className="apagado pequeno">fuera de periodo</span>
              )}
              {onQuitar && tarea.estado === "PENDIENTE" && (
                <Boton chico variante="fantasma" onClick={() => onQuitar(tarea.id)}>
                  Quitar
                </Boton>
              )}
            </div>
          </div>
        ))}
      </div>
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

function CalendarioTareas({
  tareas,
  onQuitar,
}: {
  tareas: Tarea[];
  onQuitar?: (id: Tarea["id"]) => void;
}) {
  const [mes, setMes] = useState(() => {
    const hoy = new Date();
    return new Date(hoy.getFullYear(), hoy.getMonth(), 1);
  });
  const [seleccion, setSeleccion] = useState("");
  const anio = mes.getFullYear();
  const numeroMes = mes.getMonth();
  const inicioSemana = (mes.getDay() + 6) % 7;
  const totalDias = new Date(anio, numeroMes + 1, 0).getDate();
  const prefijo = `${anio}-${String(numeroMes + 1).padStart(2, "0")}-`;
  const porDia = new Map<string, Tarea[]>();
  for (const tarea of tareas) {
    const fecha = tarea.periodoInicio;
    if (!fecha.startsWith(prefijo)) continue;
    const grupo = porDia.get(fecha);
    if (grupo) grupo.push(tarea);
    else porDia.set(fecha, [tarea]);
  }
  const fechaActiva = seleccion.startsWith(prefijo)
    ? seleccion
    : [...porDia.keys()].sort()[0];
  const tareasDelDia = fechaActiva ? porDia.get(fechaActiva) ?? [] : [];
  const moverMes = (paso: number) => {
    setMes(new Date(anio, numeroMes + paso, 1));
    setSeleccion("");
  };
  const formatoFecha = new Intl.DateTimeFormat("es-CO", {
    day: "numeric", month: "long", year: "numeric",
  });

  return (
    <div className="columna" style={{ gap: 10, marginTop: 12 }}>
      <div className="fila fila--entre" style={{ gap: 8 }}>
        <button type="button" aria-label="Mes anterior" onClick={() => moverMes(-1)}>‹</button>
        <strong style={{ textTransform: "capitalize" }}>
          {mes.toLocaleDateString("es-CO", { month: "long", year: "numeric" })}
        </strong>
        <button type="button" aria-label="Mes siguiente" onClick={() => moverMes(1)}>›</button>
      </div>
      <div style={{ display: "grid", gridTemplateColumns: "repeat(7, minmax(0, 1fr))", gap: 3 }}>
        {["Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"].map((dia) => (
          <span key={dia} className="apagado pequeno" style={{ textAlign: "center" }}>{dia}</span>
        ))}
        {Array.from({ length: inicioSemana }, (_, i) => <span key={`espacio-${i}`} />)}
        {Array.from({ length: totalDias }, (_, i) => {
          const dia = i + 1;
          const fecha = prefijo + String(dia).padStart(2, "0");
          const cantidad = porDia.get(fecha)?.length ?? 0;
          return (
            <button
              key={fecha}
              type="button"
              aria-label={`${formatoFecha.format(new Date(anio, numeroMes, dia))}: ${cantidad} tareas`}
              aria-pressed={fecha === fechaActiva}
              onClick={() => setSeleccion(fecha)}
              style={{
                minWidth: 0, minHeight: 44, padding: 2, cursor: "pointer",
                border: `1px solid ${fecha === fechaActiva ? "var(--cielo)" : "var(--ceniza-500)"}`,
                background: "var(--ceniza-900)", color: "inherit",
              }}
            >
              {dia}
              {cantidad > 0 && (
                <span aria-hidden="true" style={{ display: "block", color: "var(--cielo)" }}>● {cantidad}</span>
              )}
            </button>
          );
        })}
      </div>
      {tareasDelDia.length > 0 ? (
        <GrupoTareas
          titulo={formatoFecha.format(new Date(anio, numeroMes, Number(fechaActiva?.slice(-2))))}
          tareas={tareasDelDia}
          color="var(--cielo)"
          onQuitar={onQuitar}
        />
      ) : (
        <p className="apagado">{fechaActiva ? "No hay tareas para este día." : "No hay otras tareas pendientes este mes."}</p>
      )}
    </div>
  );
}
