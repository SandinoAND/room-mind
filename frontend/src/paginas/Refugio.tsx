import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { ErrorApi, api } from "../api/cliente";
import type { Caido, Conversacion, Refugio as DatosRefugio } from "../api/tipos";
import {
  Aviso,
  Boton,
  Cargando,
  Dialogo,
  Insignia,
  Panel,
  Sprite,
} from "../componentes/base";
import { useSesion } from "../estado/SesionContexto";

const ANIMOS: Record<string, string> = {
  BUEN_AVANCE: "Vas bien",
  AVANCE_BAJO: "Vas corto",
  CERCA_DEL_PLAZO: "Se te viene el plazo",
  TRAS_DERROTA: "Después de caer",
};

/**
 * El refugio a media ladera (epica HE-09): personajes de apoyo, dialogos
 * coherentes con tu avance real, entrega de items con limite por periodo y la
 * galeria de los que cayeron en la montana.
 */
export function Refugio() {
  const { refrescar } = useSesion();
  const [datos, setDatos] = useState<DatosRefugio | null>(null);
  const [caidos, setCaidos] = useState<Caido[]>([]);
  const [conversacion, setConversacion] = useState<Conversacion | null>(null);
  const [caidoAbierto, setCaidoAbierto] = useState<Caido | null>(null);
  const [error, setError] = useState<string | null>(null);

  const cargar = useCallback(async () => {
    try {
      setDatos(await api.get<DatosRefugio>("/refugio"));
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo entrar al refugio");
    }
  }, []);

  useEffect(() => {
    void cargar();
    void api.get<Caido[]>("/refugio/caidos").then(setCaidos).catch(() => undefined);
  }, [cargar]);

  const conversar = async (codigo: string) => {
    try {
      const salida = await api.post<Conversacion>(
        `/refugio/personajes/${codigo}/conversar`,
      );
      setConversacion(salida);
      if (salida.entrega.entregado) {
        await Promise.all([cargar(), refrescar()]);
      }
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo conversar");
    }
  };

  if (!datos) {
    return <Cargando texto="Empujando la puerta" />;
  }

  return (
    <div className="columna" style={{ gap: 18 }}>
      <div className="fila fila--entre fila--envuelve">
        <h1 className="sin-margen">El refugio</h1>
        <div className="fila fila--envuelve" style={{ gap: 8 }}>
          <Insignia variante="oro">Racha {datos.racha}</Insignia>
          <Insignia variante="cielo">
            {ANIMOS[datos.animo] ?? datos.animo}
          </Insignia>
        </div>
      </div>

      {error && <Aviso variante="error">{error}</Aviso>}

      <Panel
        titulo="A media ladera"
        variante={datos.disponible ? "brasa" : undefined}
      >
        <p>{datos.mensaje}</p>
        {!datos.disponible && (
          <Link to="/objetivos/nuevo">
            <Boton>Registrar un objetivo</Boton>
          </Link>
        )}
      </Panel>

      {datos.disponible && (
        <Panel titulo="Quienes estan dentro">
          <div className="rejilla rejilla--2">
            {datos.personajes.map((personaje) => (
              <div
                key={personaje.codigo}
                style={{
                  border: "3px solid var(--ceniza-500)",
                  background: "var(--ceniza-900)",
                  padding: 12,
                  display: "flex",
                  flexDirection: "column",
                  gap: 10,
                }}
              >
                <div className="fila" style={{ gap: 12 }}>
                  <Sprite
                    glifo={personaje.sprite}
                    tamano="grande"
                    color="var(--brasa-clara)"
                  />
                  <div>
                    <div className="mono-titulo" style={{ fontSize: 10 }}>
                      {personaje.nombre}
                    </div>
                    <div className="apagado pequeno">{personaje.rol}</div>
                  </div>
                </div>

                <p className="pequeno sin-margen">{personaje.descripcion}</p>

                <div className="fila fila--envuelve" style={{ gap: 6 }}>
                  {personaje.itemEntrega && (
                    <Insignia
                      variante={personaje.cumpleCondicion ? "musgo" : undefined}
                    >
                      Racha {personaje.rachaRequerida}
                    </Insignia>
                  )}
                  {personaje.diasParaProximaEntrega > 0 && (
                    <Insignia variante="sangre">
                      Espera {personaje.diasParaProximaEntrega} d
                    </Insignia>
                  )}
                </div>

                <Boton chico onClick={() => void conversar(personaje.codigo)}>
                  Conversar
                </Boton>
              </div>
            ))}
          </div>
        </Panel>
      )}

      {/* --------------------------- Los caidos --------------------------- */}
      <Panel titulo="Galeria de los caídos">
        <p className="apagado">
          Subieron antes que tu y no volvieron. Sus historias estan aquí para que
          dimensiones el riesgo de rendirse.
        </p>
        <div className="rejilla rejilla--3">
          {caidos.map((caido) => (
            <button
              key={caido.codigo}
              onClick={() => setCaidoAbierto(caido)}
              style={{
                textAlign: "left",
                cursor: "pointer",
                border: "3px solid var(--ceniza-500)",
                background: "var(--ceniza-900)",
                color: "var(--hueso)",
                padding: 12,
                font: "inherit",
              }}
            >
              <div className="fila" style={{ gap: 10 }}>
                <Sprite
                  glifo={caido.sprite}
                  tamano="chico"
                  color="var(--ceniza-300)"
                />
                <div>
                  <div className="mono-titulo" style={{ fontSize: 8 }}>
                    {caido.nombre}
                  </div>
                  <div className="apagado pequeno">{caido.motivoCaida}</div>
                </div>
              </div>
            </button>
          ))}
        </div>
      </Panel>

      {/* --------------------------- Dialogos ----------------------------- */}
      {conversacion && (
        <Dialogo
          titulo={conversacion.personaje}
          onCerrar={() => setConversacion(null)}
        >
          <div className="fila" style={{ gap: 14, alignItems: "flex-start" }}>
            <Sprite
              glifo={conversacion.sprite}
              tamano="grande"
              color="var(--brasa-clara)"
            />
            <p style={{ flex: 1, lineHeight: 1.6 }}>{conversacion.dialogo}</p>
          </div>

          {conversacion.retroalimentacion && (
            <Aviso variante="info">{conversacion.retroalimentacion}</Aviso>
          )}

          {conversacion.entrega.entregado ? (
            <Aviso variante="exito">{conversacion.entrega.motivo}</Aviso>
          ) : (
            <p className="apagado pequeno">{conversacion.entrega.motivo}</p>
          )}
        </Dialogo>
      )}

      {caidoAbierto && (
        <Dialogo
          titulo={caidoAbierto.nombre}
          onCerrar={() => setCaidoAbierto(null)}
        >
          <p style={{ lineHeight: 1.6 }}>{caidoAbierto.historia}</p>
          <Aviso variante="error">
            Razón por la que no supero su desafio: {caidoAbierto.motivoCaida}
          </Aviso>
          <p className="apagado pequeno sin-margen">
            Cayó en el nivel {caidoAbierto.nivelMontana} de la montaña.
          </p>
        </Dialogo>
      )}
    </div>
  );
}
