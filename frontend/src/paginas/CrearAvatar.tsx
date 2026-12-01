import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { ErrorApi, api } from "../api/cliente";
import type { Avatar, OpcionesAvatar } from "../api/tipos";
import { Aviso, Boton, Campo, Cargando, Panel } from "../componentes/base";
import { RetratoAvatar, TONOS_PIEL } from "../componentes/SpriteAvatar";
import { useSesion } from "../estado/SesionContexto";

/**
 * Creacion del avatar: apariencia y clase, con vista previa en tiempo real
 * (HE-02-HU01 y HE-02-HU02).
 */
export function CrearAvatar({ editar = false }: { editar?: boolean }) {
  const { avatar, setAvatar } = useSesion();
  const navegar = useNavigate();

  const [opciones, setOpciones] = useState<OpcionesAvatar | null>(null);
  const [nombre, setNombre] = useState(avatar?.nombre ?? "");
  const [clase, setClase] = useState(avatar?.claseCodigo ?? "EXPLORADOR");
  const [tonoPiel, setTonoPiel] = useState(avatar?.tonoPiel ?? "medio");
  const [colorCabello, setColorCabello] = useState(avatar?.colorCabello ?? "castano");
  const [colorOjos, setColorOjos] = useState(avatar?.colorOjos ?? "miel");
  const [modeloGuardado, rasgoGuardado] = (avatar?.rasgo ?? "neutro").split(":");
  const [modelo, setModelo] = useState<"hombre" | "mujer" | null>(
    modeloGuardado === "hombre" || modeloGuardado === "mujer" ? modeloGuardado : null,
  );
  const [rasgo, setRasgo] = useState(rasgoGuardado ?? modeloGuardado);
  const [error, setError] = useState<string | null>(null);
  const [guardando, setGuardando] = useState(false);

  useEffect(() => {
    void api
      .get<OpcionesAvatar>("/avatares/opciones")
      .then(setOpciones)
      .catch((e: unknown) =>
        setError(e instanceof ErrorApi ? e.message : "No se pudo cargar el catalogo"),
      );
  }, []);

  if (!opciones) {
    return <Cargando texto="Preparando la forja" />;
  }

  const claseElegida = opciones.clases.find((c) => c.codigo === clase);
  const estiloVisual = claseElegida?.estiloVisual ?? "verde";

  const guardar = async () => {
    if (!modelo || guardando) return;
    setError(null);
    setGuardando(true);
    try {
      const cambios = {
        nombre,
        claseCodigo: clase,
        tonoPiel,
        colorCabello,
        colorOjos,
        rasgo: `${modelo}:${rasgo}`,
      };
      const actualizado = editar
        ? await api.put<Avatar>("/avatares/me", cambios)
        : await api.post<Avatar>("/avatares", cambios);
      setAvatar(actualizado);
      navegar(editar ? "/perfil" : "/panel");
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo guardar el avatar");
    } finally {
      setGuardando(false);
    }
  };

  const Selector = ({
    etiqueta,
    valor,
    opcionesLista,
    onCambio,
  }: {
    etiqueta: string;
    valor: string;
    opcionesLista: string[];
    onCambio: (v: string) => void;
  }) => (
    <div style={{ marginBottom: 16 }}>
      <span className="campo__etiqueta">{etiqueta}</span>
      <div className="fila fila--envuelve" style={{ gap: 6 }}>
        {opcionesLista.map((opcion) => (
          <button
            key={opcion}
            className={`pixel-boton pixel-boton--chico${
              valor === opcion ? "" : " pixel-boton--fantasma"
            }`}
            onClick={() => onCambio(opcion)}
          >
            {opcion}
          </button>
        ))}
      </div>
    </div>
  );

  return (
    <div style={{ maxWidth: 980, margin: "0 auto", padding: "24px 16px" }}>
      <h1 style={{ color: "var(--brasa)" }}>{editar ? "Editar avatar" : "Forja tu personaje"}</h1>
      <p className="apagado" style={{ maxWidth: 620 }}>
        Nadie conoce tu nombre todavía. Elige como te ves y que clase de
        escalador vas a ser: la clase cambia como te comportas en la mazmorra.
      </p>

      {error && <Aviso variante="error">{error}</Aviso>}

      <div
        style={{
          display: "grid",
          gap: 20,
          gridTemplateColumns: "repeat(auto-fit, minmax(min(100%, 300px), 1fr))",
          marginTop: 20,
        }}
      >
        {/* ---------------------------- Vista previa ------------------------- */}
        <Panel titulo="Vista previa en tiempo real" variante="brasa">
          <div className="centrado">
            <RetratoAvatar
              apariencia={{
                tonoPiel,
                colorCabello,
                colorOjos,
                rasgo: modelo ? `${modelo}:${rasgo}` : rasgo,
                estiloVisual,
                etapaVisual: avatar?.etapaVisual ?? 1,
              }}
              tamano={200}
              animado
            />
            <h3 style={{ marginTop: 16 }}>{nombre || "Sin nombre"}</h3>
            <div className="mono-titulo" style={{ color: "var(--brasa-clara)" }}>
              {claseElegida?.nombre ?? clase}
            </div>
            {claseElegida && (
              <p className="apagado pequeno" style={{ marginTop: 10 }}>
                {claseElegida.descripcion}
              </p>
            )}
            {claseElegida && (
              <p className="pequeno" style={{ color: "var(--musgo)" }}>
                Bono de preparación en la mazmorra: +
                {claseElegida.bonoPreparacion}
              </p>
            )}
          </div>
        </Panel>

        {/* ------------------------------ Opciones --------------------------- */}
        <div className="columna">
          <Panel titulo="Elige tu avatar">
            <div className="fila fila--envuelve" style={{ gap: 10 }}>
              {(["hombre", "mujer"] as const).map((opcion) => (
                <button
                  key={opcion}
                  type="button"
                  aria-pressed={modelo === opcion}
                  className={`pixel-boton${modelo === opcion ? "" : " pixel-boton--fantasma"}`}
                  onClick={() => setModelo(opcion)}
                  style={{ display: "grid", justifyItems: "center", flex: "1 1 125px", gap: 8 }}
                >
                  <RetratoAvatar
                    apariencia={{ tonoPiel, colorCabello, colorOjos,
                      rasgo: `${opcion}:${rasgo}`, estiloVisual, etapaVisual: 1 }}
                    tamano={104}
                  />
                  <span>{opcion === "hombre" ? "Hombre" : "Mujer"}</span>
                </button>
              ))}
            </div>
          </Panel>
          <Panel titulo="Identidad">
            <Campo etiqueta="Nombre del personaje">
              <input
                value={nombre}
                onChange={(e) => setNombre(e.target.value)}
                maxLength={60}
                placeholder="Como quieres que te llamen en la montaña"
              />
            </Campo>
          </Panel>

          <Panel titulo="Clase o arquetipo">
            <div className="columna" style={{ gap: 8 }}>
              {opciones.clases.map((opcion) => (
                <button
                  key={opcion.codigo}
                  onClick={() => setClase(opcion.codigo)}
                  style={{
                    textAlign: "left",
                    cursor: "pointer",
                    border: "3px solid",
                    borderColor:
                      clase === opcion.codigo ? "var(--brasa)" : "var(--ceniza-500)",
                    background:
                      clase === opcion.codigo
                        ? "var(--ceniza-600)"
                        : "var(--ceniza-900)",
                    color: "var(--hueso)",
                    padding: 10,
                    font: "inherit",
                  }}
                >
                  <div className="fila" style={{ gap: 10 }}>
                    <span className="sprite sprite--chico">{opcion.icono}</span>
                    <div>
                      <div className="mono-titulo" style={{ fontSize: 9 }}>
                        {opcion.nombre}
                      </div>
                      <div className="pequeno apagado">{opcion.descripcion}</div>
                    </div>
                  </div>
                </button>
              ))}
            </div>
          </Panel>

          <Panel titulo="Apariencia">
            <div role="group" aria-label="Tono de piel" style={{ marginBottom: 16 }}>
              <span className="campo__etiqueta">Tono de piel</span>
              <div className="fila fila--envuelve" style={{ gap: 8 }}>
                {opciones.tonosPiel.filter((tono) => tono !== "ceniza").map((tono, indice) => (
                  <button
                    key={tono}
                    type="button"
                    aria-label={`Tono de piel ${indice + 1}`}
                    aria-pressed={tonoPiel === tono}
                    className="pixel-boton pixel-boton--chico pixel-boton--fantasma"
                    onClick={() => setTonoPiel(tono)}
                    style={{ width: 44, height: 44, padding: 5, outline: tonoPiel === tono ? "2px solid var(--brasa)" : undefined }}
                  >
                    <span aria-hidden="true" style={{ display: "grid", placeItems: "center", width: "100%", height: "100%", background: TONOS_PIEL[tono], color: "#141018", textShadow: "0 0 3px white" }}>
                      {tonoPiel === tono ? "✓" : ""}
                    </span>
                  </button>
                ))}
              </div>
            </div>
            {opciones.tonosPiel.includes("ceniza") && (
              <div style={{ marginBottom: 16 }}>
                <span className="campo__etiqueta">Apariencia fantástica</span>
                <button type="button" aria-pressed={tonoPiel === "ceniza"} onClick={() => setTonoPiel("ceniza")}
                  className={`pixel-boton pixel-boton--chico${tonoPiel === "ceniza" ? "" : " pixel-boton--fantasma"}`}>
                  Ceniza
                </button>
              </div>
            )}
            <Selector
              etiqueta="Cabello"
              valor={colorCabello}
              opcionesLista={opciones.coloresCabello}
              onCambio={setColorCabello}
            />
            <Selector
              etiqueta="Ojos"
              valor={colorOjos}
              opcionesLista={opciones.coloresOjos}
              onCambio={setColorOjos}
            />
            <Selector
              etiqueta="Rasgo"
              valor={rasgo}
              opcionesLista={opciones.rasgos}
              onCambio={setRasgo}
            />
          </Panel>

          <Boton bloque onClick={guardar} deshabilitado={guardando || !modelo}>
            {guardando ? "Guardando..." : editar ? "Guardar cambios" : "Empezar la subida"}
          </Boton>
          {editar && (
            <Boton variante="fantasma" onClick={() => navegar("/perfil")} deshabilitado={guardando}>
              Cancelar
            </Boton>
          )}
        </div>
      </div>
    </div>
  );
}
