import { useEffect, useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { api } from "../api/cliente";
import type { DetalleObjetivo, ResumenObjetivo, Tarea } from "../api/tipos";
import { Aviso, Boton, Cargando, Panel } from "../componentes/base";

type Entrada = { tarea: Tarea; mision: Pick<ResumenObjetivo, "id" | "titulo"> };

function fechaIso(fecha: Date) {
  const mes = String(fecha.getMonth() + 1).padStart(2, "0");
  const dia = String(fecha.getDate()).padStart(2, "0");
  return `${fecha.getFullYear()}-${mes}-${dia}`;
}

export function CalendarioMisiones() {
  const { hash } = useLocation();
  const [fecha, setFecha] = useState(() => new Date());
  const [entradas, setEntradas] = useState<Entrada[] | null>(null);
  const [fallos, setFallos] = useState(0);
  const [intento, reintentar] = useState(0);

  useEffect(() => {
    let vigente = true;
    async function cargar() {
      try {
        const misiones = await api.get<ResumenObjetivo[]>("/objetivos");
        const exitos: Entrada[] = [];
        let errores = 0;
        for (let i = 0; i < misiones.length && vigente; i += 6) {
          const lote = misiones.slice(i, i + 6);
          const detalles = await Promise.allSettled(
            lote.map((mision) => api.get<DetalleObjetivo>(`/objetivos/${mision.id}`)),
          );
          for (const detalle of detalles) {
            if (detalle.status === "rejected") {
              errores++;
              continue;
            }
            const { id, titulo, tareas } = detalle.value;
            for (const tarea of tareas) exitos.push({ tarea, mision: { id, titulo } });
          }
        }
        if (vigente) {
          setEntradas(exitos);
          setFallos(errores);
        }
      } catch {
        if (vigente) {
          setEntradas([]);
          setFallos(-1);
        }
      }
    }
    void cargar();
    return () => { vigente = false; };
  }, [intento]);

  const anio = fecha.getFullYear();
  const mes = fecha.getMonth();
  const inicio = (new Date(anio, mes, 1).getDay() + 6) % 7;
  const dias = Array.from({ length: new Date(anio, mes + 1, 0).getDate() }, (_, i) => {
    const dia = new Date(anio, mes, i + 1);
    const clave = fechaIso(dia);
    const tareas = entradas?.filter(({ tarea }) =>
      tarea.periodoInicio <= clave && clave <= tarea.periodoFin,
    ) ?? [];
    return { dia, clave, tareas };
  });
  const seleccion = fechaIso(fecha);
  const tareasDelDia = dias[fecha.getDate() - 1]?.tareas ?? [];
  const mover = (paso: number) => setFecha(new Date(anio, mes + paso, 1));

  return (
    <section id="calendario-misiones">
      <Panel titulo="Calendario de misiones">
        {hash === "#calendario-misiones" && <p className="apagado pequeno">Tareas de todas tus misiones.</p>}
        {fallos !== 0 && (
          <Aviso variante="error">
            <p>{fallos === -1 ? "No se pudo cargar el calendario." : `No se pudieron cargar las tareas de ${fallos} misiones.`}</p>
            <Boton chico onClick={() => { setEntradas(null); setFallos(0); reintentar(intento + 1); }}>
              Reintentar
            </Boton>
          </Aviso>
        )}
        {entradas === null ? <Cargando texto="Cargando tareas" /> : (
          <>
            <div className="fila fila--entre fila--envuelve" style={{ gap: 8, marginBottom: 12 }}>
              <Boton chico onClick={() => mover(-1)}>Mes anterior</Boton>
              <strong style={{ textTransform: "capitalize" }}>
                {fecha.toLocaleDateString("es-CO", { month: "long", year: "numeric" })}
              </strong>
              <Boton chico onClick={() => mover(1)}>Mes siguiente</Boton>
              <Boton chico variante="fantasma" onClick={() => setFecha(new Date())}>Hoy</Boton>
            </div>
            <div style={{ display: "grid", gridTemplateColumns: "repeat(7, minmax(0, 1fr))", gap: 3 }}>
              {["Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"].map((nombre) => (
                <span key={nombre} className="pequeno" style={{ textAlign: "center" }}>{nombre}</span>
              ))}
              {Array.from({ length: inicio }, (_, i) => <span key={`vacío-${i}`} />)}
              {dias.map(({ dia, clave, tareas }) => (
                <button
                  key={clave}
                  type="button"
                  aria-label={`${clave}: ${tareas.length} tareas`}
                  aria-pressed={seleccion === clave}
                  onClick={() => setFecha(dia)}
                  style={{
                    minHeight: 44, minWidth: 0, padding: 2, cursor: "pointer", color: "inherit",
                    background: "var(--ceniza-900)",
                    border: `2px solid ${seleccion === clave ? "var(--brasa)" : "var(--ceniza-500)"}`,
                  }}
                >
                  {dia.getDate()}
                  {tareas.length > 0 && <span style={{ display: "block", color: "var(--cielo)" }}>● {tareas.length}</span>}
                </button>
              ))}
            </div>
            <h3 style={{ marginTop: 16 }}>{fecha.toLocaleDateString("es-CO", { dateStyle: "long" })}</h3>
            {tareasDelDia.length === 0 ? <p className="apagado">No hay tareas registradas para este día.</p> : (
              <ul style={{ paddingLeft: 20 }}>
                {tareasDelDia.map(({ tarea, mision }) => (
                  <li key={`${mision.id}-${tarea.id}`} style={{ marginBottom: 8 }}>
                    <strong>{tarea.titulo}</strong> · <Link to={`/objetivos/${mision.id}`}>{mision.titulo}</Link>
                    <div className="apagado pequeno">
                      {tarea.estado.toLowerCase()} · {tarea.periodoInicio} – {tarea.periodoFin}
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </>
        )}
      </Panel>
    </section>
  );
}
