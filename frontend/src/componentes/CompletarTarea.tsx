import { useEffect, useRef, useState } from "react";
import { ErrorApi, api } from "../api/cliente";
import type {
  RequisitosTarea,
  ResultadoCumplimiento,
  Tarea,
} from "../api/tipos";
import { Aviso, Boton, Campo, Cargando, Dialogo, Sprite } from "./base";

/**
 * Dialogo de cumplimiento de una tarea.
 *
 * Cubre tres historias seguidas: muestra los requisitos antes de registrar
 * nada (HE-10-HU01), pide la confirmacion explicita y la evidencia cuando la
 * categoria la exige (HE-10-HU02), y presenta la recompensa obtenida con el
 * detalle de experiencia, items y logros (HE-05-HU05).
 */
export function CompletarTarea({
  tarea,
  onCerrar,
  onCompletada,
}: {
  tarea: Tarea;
  onCerrar: () => void;
  onCompletada: (resultado: ResultadoCumplimiento) => void;
}) {
  const [requisitos, setRequisitos] = useState<RequisitosTarea | null>(null);
  const [evidencia, setEvidencia] = useState("");
  const [imagen, setImagen] = useState<string | null>(null);
  const selectorImagen = useRef<HTMLInputElement>(null);
  const [leyendoImagen, setLeyendoImagen] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);
  const [resultado, setResultado] = useState<ResultadoCumplimiento | null>(null);

  useEffect(() => {
    void api
      .get<RequisitosTarea>(`/tareas/${tarea.id}/requisitos`)
      .then(setRequisitos)
      .catch((e: unknown) =>
        setError(
          e instanceof ErrorApi ? e.message : "No se pudieron leer los requisitos",
        ),
      );
  }, [tarea.id]);

  const confirmar = async () => {
    setError(null);
    setEnviando(true);
    try {
      const salida = await api.patch<ResultadoCumplimiento>(
        `/tareas/${tarea.id}/completar`,
        { evidencia: evidencia.trim() || null, imagenEvidencia: imagen },
      );
      setResultado(salida);
      onCompletada(salida);
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo registrar la tarea");
    } finally {
      setEnviando(false);
    }
  };

  // ---------------------------- Pantalla de recompensa ----------------------

  if (resultado) {
    const entrega = resultado.entrega;
    return (
      <Dialogo titulo="Registro aceptado" onCerrar={onCerrar} variante="brasa">
        <div className="centrado">
          <Sprite glifo="*" tamano="grande" color="var(--oro)" />
          <h3 style={{ marginTop: 14 }}>{entrega.mensaje}</h3>
        </div>

        <div className="columna" style={{ gap: 10, marginTop: 14 }}>
          {entrega.experiencia > 0 && (
            <div className="fila fila--entre">
              <span className="mono-titulo">Experiencia</span>
              <span style={{ color: "var(--cielo)" }}>
                +{entrega.experiencia} XP
              </span>
            </div>
          )}
          {entrega.subioNivel && (
            <Aviso variante="exito">
              Subiste al nivel {entrega.nivelNuevo}.
              {entrega.evoluciono &&
                " Tu avatar cambio de apariencia: alcanzaste una nueva etapa de evolución."}
            </Aviso>
          )}
          {entrega.itemsEntregados.length > 0 && (
            <div className="fila fila--entre">
              <span className="mono-titulo">Ítems</span>
              <span style={{ color: "var(--musgo)" }}>
                {entrega.itemsEntregados.join(", ")}
              </span>
            </div>
          )}
          {entrega.logrosDesbloqueados.length > 0 && (
            <Aviso variante="alerta">
              Logro desbloqueado: {entrega.logrosDesbloqueados.join(", ")}
            </Aviso>
          )}
          <div className="fila fila--entre">
            <span className="mono-titulo">Preparación</span>
            <span>{resultado.nivelPreparacion}/100</span>
          </div>
          {resultado.penalizacionLevantada && (
            <Aviso variante="exito">
              La marca del dios de las mentiras se borro: cumpliste lo que
              prometiste y tu experiencia vuelve a contar completa.
            </Aviso>
          )}
          {resultado.avisoSospecha && (
            <Aviso variante="error">
              <strong>Revisa tu registro.</strong> {resultado.avisoSospecha} No
              se aplico ningún castigo todavía: puedes confirmar o corregir el
              registro desde tu perfil.
            </Aviso>
          )}
        </div>
      </Dialogo>
    );
  }

  // ------------------------------ Requisitos --------------------------------

  return (
    <Dialogo titulo="Antes de dar la tarea por cumplida" onCerrar={onCerrar}>
      {!requisitos ? (
        <Cargando texto="Leyendo las reglas" />
      ) : (
        <>
          <h3>{requisitos.titulo}</h3>
          {error && <Aviso variante="error">{error}</Aviso>}

          <h4 style={{ marginTop: 14 }}>Requisitos</h4>
          <ul style={{ paddingLeft: 22, margin: "0 0 14px" }}>
            {requisitos.requisitos.map((requisito) => (
              <li key={requisito} style={{ marginBottom: 6 }}>
                {requisito}
              </li>
            ))}
          </ul>

          <div className="fila fila--entre" style={{ marginBottom: 14 }}>
            <span className="mono-titulo">Recompensa base</span>
            <span style={{ color: "var(--cielo)" }}>
              {requisitos.experiencia} XP
            </span>
          </div>

          {!requisitos.dentroDePeriodo && (
            <Aviso variante="error">
              Esta tarea esta fuera de su periodo válido, así que no otorga
              recompensa. Su periodo fue del {tarea.periodoInicio} al{" "}
              {tarea.periodoFin}.
            </Aviso>
          )}

          <Campo
            etiqueta={
              requisitos.requiereEvidencia
                ? "Nota de cumplimiento (obligatoria)"
                : "Nota de respaldo (opcional)"
            }
            ayuda="Describe en una linea que hiciste. El sello de tiempo lo pone el servidor."
          >
            <textarea
              value={evidencia}
              onChange={(e) => setEvidencia(e.target.value)}
              maxLength={500}
              placeholder="Que hiciste exactamente"
            />
          </Campo>

          <Campo etiqueta="Adjuntar imagen (opcional)" ayuda="PNG o JPEG, hasta 256 KB.">
            <input
              ref={selectorImagen}
              type="file"
              hidden
              accept="image/png,image/jpeg"
              disabled={enviando || leyendoImagen}
              onChange={(event) => {
                const archivo = event.currentTarget.files?.[0];
                event.currentTarget.value = "";
                if (!archivo) return;
                setError(null);
                setImagen(null);
                if (!["image/png", "image/jpeg"].includes(archivo.type) ||
                    archivo.size > 256 * 1024 || archivo.size === 0) {
                  setError("Selecciona una imagen PNG o JPEG de hasta 256 KB.");
                  return;
                }
                setLeyendoImagen(true);
                const lector = new FileReader();
                lector.onload = () => setImagen(String(lector.result));
                lector.onerror = () => setError("No se pudo leer la imagen.");
                lector.onloadend = () => setLeyendoImagen(false);
                lector.readAsDataURL(archivo);
              }}
            />
            <Boton
              chico
              variante="fantasma"
              deshabilitado={enviando || leyendoImagen}
              onClick={() => selectorImagen.current?.click()}
            >
              {leyendoImagen ? "Leyendo imagen..." : imagen ? "Cambiar imagen" : "Seleccionar imagen"}
            </Boton>
          </Campo>
          {imagen && (
            <div className="columna" style={{ gap: 8, marginBottom: 12 }}>
              <img src={imagen} alt="Vista previa de la evidencia" style={{ maxWidth: "100%", maxHeight: 160, objectFit: "contain" }} />
              <Boton chico variante="fantasma" onClick={() => setImagen(null)} deshabilitado={enviando}>Quitar imagen</Boton>
            </div>
          )}
          <Aviso variante="alerta">{requisitos.advertencia}</Aviso>

          <div className="fila" style={{ gap: 10, marginTop: 6 }}>
            <Boton
              variante="exito"
              onClick={confirmar}
              deshabilitado={
                enviando || leyendoImagen ||
                !requisitos.dentroDePeriodo ||
                (requisitos.requiereEvidencia && evidencia.trim().length === 0)
              }
            >
              {enviando ? "Registrando..." : "Confirmo que la cumpli"}
            </Boton>
            <Boton variante="fantasma" onClick={onCerrar}>
              Todavía no
            </Boton>
          </div>
        </>
      )}
    </Dialogo>
  );
}
