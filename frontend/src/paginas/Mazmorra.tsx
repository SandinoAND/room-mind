import { useCallback, useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { ErrorApi, api } from "../api/cliente";
import type { PuertaMazmorra, ResultadoMazmorra } from "../api/tipos";
import {
  Aviso,
  Barra,
  Boton,
  Campo,
  Cargando,
  Insignia,
  Panel,
  Sprite,
} from "../componentes/base";
import { useSesion } from "../estado/SesionContexto";

/**
 * La mazmorra: entrada al vencer el plazo (HE-08-HU04), resolucion por etapas
 * con su explicacion (HE-08-HU05), penalizacion acotada (HE-08-HU06) y
 * reintento con un plazo nuevo (HE-08-HU07).
 *
 * Las etapas se revelan una a una para que el desenlace se sienta como el
 * final de una partida y no como una respuesta de API.
 */
export function Mazmorra() {
  const { id } = useParams<{ id: string }>();
  const navegar = useNavigate();
  const { refrescar } = useSesion();

  const [puerta, setPuerta] = useState<PuertaMazmorra | null>(null);
  const [resultado, setResultado] = useState<ResultadoMazmorra | null>(null);
  const [etapasVisibles, setEtapasVisibles] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [enfrentando, setEnfrentando] = useState(false);
  const [nuevoPlazo, setNuevoPlazo] = useState("");

  const cargar = useCallback(async () => {
    if (!id) {
      return;
    }
    try {
      setPuerta(await api.get<PuertaMazmorra>(`/objetivos/${id}/mazmorra`));
    } catch (e) {
      setError(
        e instanceof ErrorApi ? e.message : "No se pudo abrir la mazmorra",
      );
    }
  }, [id]);

  useEffect(() => {
    void cargar();
  }, [cargar]);

  // Revelado progresivo de las etapas del enfrentamiento.
  useEffect(() => {
    if (!resultado || etapasVisibles >= resultado.etapas.length) {
      return;
    }
    const temporizador = window.setTimeout(
      () => setEtapasVisibles((previas) => previas + 1),
      900,
    );
    return () => window.clearTimeout(temporizador);
  }, [resultado, etapasVisibles]);

  const enfrentar = async () => {
    setError(null);
    setEnfrentando(true);
    try {
      const salida = await api.post<ResultadoMazmorra>(
        `/objetivos/${id}/mazmorra/enfrentar`,
      );
      setResultado(salida);
      setEtapasVisibles(0);
      await refrescar();
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "El enfrentamiento fallo");
    } finally {
      setEnfrentando(false);
    }
  };

  const reintentar = async () => {
    try {
      await api.post(`/objetivos/${id}/reintento`, { fechaLimite: nuevoPlazo });
      navegar(`/objetivos/${id}`);
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo reintentar");
    }
  };

  if (error && !puerta) {
    return <Aviso variante="error">{error}</Aviso>;
  }
  if (!puerta) {
    return <Cargando texto="Bajando a la mazmorra" />;
  }

  const minimo = new Date(Date.now() + 86400000).toISOString().slice(0, 10);
  const revelado = resultado && etapasVisibles >= resultado.etapas.length;

  // ------------------------------------------------------------------------
  // Resultado del enfrentamiento
  // ------------------------------------------------------------------------

  if (resultado) {
    const victoria = resultado.resultado === "VICTORIA";
    return (
      <div className="columna" style={{ gap: 18 }}>
        <Panel
          titulo={victoria ? "Victoria" : "Derrota"}
          variante={victoria ? "brasa" : "peligro"}
        >
          <div className="centrado">
            <Sprite
              glifo={victoria ? "V" : "x"}
              tamano="grande"
              color={victoria ? "var(--musgo)" : "var(--sangre)"}
              className={victoria ? "flota" : "tiembla"}
            />
            <h1 style={{ marginTop: 14 }}>
              {victoria ? "El enemigo cayó" : "No fue esta vez"}
            </h1>
          </div>

          <div className="fila fila--entre" style={{ marginTop: 10 }}>
            <Insignia variante="cielo">
              Tu poder {resultado.poderJugador}
            </Insignia>
            <Insignia variante="sangre">
              Enemigo {resultado.poderEnemigo}
            </Insignia>
          </div>
        </Panel>

        {/* -------------------------- Etapas ----------------------------- */}
        <Panel titulo="Como se resolvio">
          <div className="columna" style={{ gap: 10 }}>
            {resultado.etapas.slice(0, etapasVisibles).map((etapa) => (
              <div
                key={etapa.numero}
                className="entra"
                style={{
                  border: `3px solid ${
                    etapa.superada ? "var(--musgo)" : "var(--sangre)"
                  }`,
                  borderLeftWidth: 10,
                  padding: 12,
                  background: "var(--ceniza-900)",
                }}
              >
                <div className="fila fila--entre fila--envuelve">
                  <span className="mono-titulo">
                    Etapa {etapa.numero}: {etapa.nombre}
                  </span>
                  <Insignia variante={etapa.superada ? "musgo" : "sangre"}>
                    {etapa.superada ? "superada" : "fallida"}
                  </Insignia>
                </div>
                <p className="sin-margen" style={{ marginTop: 8 }}>
                  {etapa.narracion}
                </p>
                <p className="apagado pequeno sin-margen">
                  Exigia {etapa.exigencia} de poder; llevabas {etapa.poderJugador}.
                </p>
              </div>
            ))}
            {!revelado && (
              <div className="mono-titulo parpadea centrado" style={{ padding: 10 }}>
                ...
              </div>
            )}
          </div>
        </Panel>

        {revelado && (
          <>
            <Panel titulo="Desenlace">
              <p>{resultado.narracion}</p>
              <Aviso variante="info">{resultado.explicacion}</Aviso>

              {victoria ? (
                <div className="columna" style={{ gap: 10 }}>
                  <div className="fila fila--entre">
                    <span className="mono-titulo">Experiencia ganada</span>
                    <span style={{ color: "var(--cielo)" }}>
                      +{resultado.entrega.experiencia} XP
                    </span>
                  </div>
                  {resultado.entrega.subioNivel && (
                    <Aviso variante="exito">
                      Subiste al nivel {resultado.entrega.nivelNuevo}.
                      {resultado.entrega.evoluciono &&
                        " Tu avatar evoluciono de apariencia."}
                    </Aviso>
                  )}
                  {resultado.entrega.itemsEntregados.length > 0 && (
                    <div className="fila fila--entre">
                      <span className="mono-titulo">Botín</span>
                      <span style={{ color: "var(--oro)" }}>
                        {resultado.entrega.itemsEntregados.join(", ")}
                      </span>
                    </div>
                  )}
                  {resultado.fragmentoDesbloqueado && (
                    <Aviso variante="alerta">
                      Se revelo un fragmento de la historia del mundo.{" "}
                      <Link to="/montana">Léelo en la montaña sagrada.</Link>
                    </Aviso>
                  )}
                </div>
              ) : (
                <div className="columna" style={{ gap: 10 }}>
                  <div className="fila fila--entre">
                    <span className="mono-titulo">Penalización</span>
                    <span style={{ color: "var(--sangre)" }}>
                      -{resultado.experienciaPerdida} XP
                    </span>
                  </div>
                  <Aviso variante="alerta">
                    La penalización tiene un tope y tu avatar nunca baja del
                    nivel mínimo. El progreso real del objetivo y las tareas que
                    ya cumpliste no se borran.
                  </Aviso>
                </div>
              )}
            </Panel>

            {resultado.puedeReintentar && (
              <Panel titulo="Volver a intentarlo">
                <p>
                  Define un plazo nuevo y la fase de preparación se reinicia. Se
                  conserva el registro de este intento.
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
              </Panel>
            )}

            <div className="fila" style={{ gap: 10 }}>
              <Link to={`/objetivos/${id}`}>
                <Boton variante="fantasma">Ver la misión</Boton>
              </Link>
              <Link to="/panel">
                <Boton variante="fantasma">Volver al panel</Boton>
              </Link>
            </div>
          </>
        )}
      </div>
    );
  }

  // ------------------------------------------------------------------------
  // Puerta de la mazmorra
  // ------------------------------------------------------------------------

  return (
    <div className="columna" style={{ gap: 18 }}>
      {error && <Aviso variante="error">{error}</Aviso>}

      <Panel
        titulo={puerta.ambiente}
        variante={puerta.habilitada ? "peligro" : undefined}
      >
        <div className="centrado">
          <Sprite
            glifo="X"
            tamano="grande"
            color={puerta.habilitada ? "var(--sangre)" : "var(--ceniza-300)"}
            className={puerta.habilitada ? "flota" : undefined}
          />
          <h1 style={{ marginTop: 14 }}>{puerta.enemigoNombre}</h1>
        </div>

        <p style={{ marginTop: 10 }}>{puerta.enemigoBiografia}</p>

        <div style={{ margin: "18px 0" }}>
          <span className="campo__etiqueta">Tu nivel de preparación</span>
          <Barra
            valor={puerta.nivelPreparacion}
            variante={
              puerta.nivelPreparacion >= 60
                ? "preparacion"
                : puerta.nivelPreparacion >= 30
                  ? "oro"
                  : "peligro"
            }
            texto={`${puerta.nivelPreparacion}/100`}
            alta
          />
        </div>

        <Aviso variante={puerta.habilitada ? "alerta" : "info"}>
          {puerta.mensaje}
        </Aviso>

        {puerta.habilitada ? (
          <div className="columna" style={{ gap: 10 }}>
            <p className="apagado pequeno sin-margen">
              El resultado depende de tu preparación, del nivel de tu avatar, de
              tu clase y de los ítems que lleves equipados. Revisa tu inventario
              antes de entrar: no hay vuelta atras.
            </p>
            <div className="fila fila--envuelve" style={{ gap: 10 }}>
              <Boton
                variante="peligro"
                onClick={enfrentar}
                deshabilitado={enfrentando}
              >
                {enfrentando ? "Enfrentando..." : "Enfrentar la mazmorra"}
              </Boton>
              <Link to="/inventario">
                <Boton variante="fantasma">Equipar ítems</Boton>
              </Link>
            </div>
          </div>
        ) : (
          <div className="fila" style={{ gap: 10 }}>
            <Link to={`/objetivos/${id}`}>
              <Boton variante="fantasma">Seguir preparandome</Boton>
            </Link>
          </div>
        )}
      </Panel>
    </div>
  );
}
