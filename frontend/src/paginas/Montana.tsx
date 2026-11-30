import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../api/cliente";
import type { Fragmento, Montana as DatosMontana } from "../api/tipos";
import {
  Barra,
  Boton,
  Cargando,
  Dialogo,
  Insignia,
  Panel,
  Sprite,
  Vacio,
} from "../componentes/base";

/**
 * La montana sagrada (HE-04-HU02) y la biblioteca de la historia del mundo
 * (HE-04-HU01).
 *
 * La montana se dibuja de la cumbre hacia abajo: cada objetivo es un nivel, y
 * los fragmentos sellados se muestran como silueta para que se note cuanto
 * camino falta.
 */
export function Montana() {
  const [datos, setDatos] = useState<DatosMontana | null>(null);
  const [fragmentos, setFragmentos] = useState<Fragmento[]>([]);
  const [abierto, setAbierto] = useState<Fragmento | null>(null);

  useEffect(() => {
    void api.get<DatosMontana>("/narrativa/montana").then(setDatos).catch(() => undefined);
    void api
      .get<Fragmento[]>("/narrativa/historia")
      .then(setFragmentos)
      .catch(() => undefined);
  }, []);

  if (!datos) {
    return <Cargando texto="Mirando hacia la cumbre" />;
  }

  // Se recorre de arriba hacia abajo para que la cumbre quede en la cabecera.
  const niveles = [...datos.niveles].sort(
    (a, b) => b.nivelMontana - a.nivelMontana,
  );

  return (
    <div className="columna" style={{ gap: 18 }}>
      <div className="fila fila--entre fila--envuelve">
        <h1 className="sin-margen">La montaña sagrada</h1>
        <div className="fila fila--envuelve" style={{ gap: 8 }}>
          <Insignia variante="musgo">
            {datos.alturaAlcanzada} niveles superados
          </Insignia>
          <Insignia variante="violeta">
            {datos.fragmentosRevelados}/{datos.fragmentosTotales} fragmentos
          </Insignia>
        </div>
      </div>

      <Panel titulo="La ladera">
        {niveles.length === 0 ? (
          <Vacio
            glifo="^"
            titulo="La montaña todavía no tiene niveles"
            detalle="Cada objetivo que registras se convierte en un nivel de la montaña. Crea el primero y empieza a subir."
            accion={
              <Link to="/objetivos/nuevo">
                <Boton>Registrar un objetivo</Boton>
              </Link>
            }
          />
        ) : (
          <div className="columna" style={{ gap: 0 }}>
            <div className="centrado" style={{ marginBottom: 10 }}>
              <Sprite glifo="^" tamano="grande" color="var(--oro)" />
              <div className="mono-titulo apagado" style={{ marginTop: 6 }}>
                La cumbre
              </div>
            </div>

            {niveles.map((nivel, indice) => (
              <div
                key={nivel.objetivoId}
                style={{
                  // Cada nivel se indenta un poco para dibujar la silueta.
                  marginLeft: Math.min(indice * 14, 70),
                  marginRight: Math.min(indice * 14, 70),
                  borderLeft: "4px solid var(--ceniza-500)",
                  borderRight: "4px solid var(--ceniza-500)",
                  borderTop: "4px solid var(--ceniza-500)",
                  borderBottom:
                    indice === niveles.length - 1
                      ? "4px solid var(--ceniza-500)"
                      : "none",
                  background: nivel.superado
                    ? "rgba(126, 231, 135, 0.08)"
                    : nivel.fallido
                      ? "rgba(248, 81, 73, 0.08)"
                      : "var(--ceniza-900)",
                  padding: 14,
                }}
              >
                <div className="fila fila--entre fila--envuelve" style={{ gap: 10 }}>
                  <div className="fila" style={{ gap: 12 }}>
                    <Sprite
                      glifo={nivel.superado ? "V" : nivel.fallido ? "x" : "X"}
                      color={
                        nivel.superado
                          ? "var(--musgo)"
                          : nivel.fallido
                            ? "var(--sangre)"
                            : "var(--brasa)"
                      }
                    />
                    <div>
                      <div className="mono-titulo" style={{ fontSize: 9 }}>
                        Nivel {nivel.nivelMontana}: {nivel.titulo}
                      </div>
                      <div className="apagado pequeno">
                        {nivel.enemigo} - {nivel.ambiente}
                      </div>
                    </div>
                  </div>
                  <div style={{ minWidth: 160 }}>
                    <Barra
                      valor={nivel.nivelPreparacion}
                      variante={nivel.superado ? "preparacion" : "oro"}
                      texto={
                        nivel.superado
                          ? "superado"
                          : nivel.fallido
                            ? "caiste aquí"
                            : `${nivel.nivelPreparacion}%`
                      }
                    />
                  </div>
                  <Link to={`/objetivos/${nivel.objetivoId}`}>
                    <Boton chico variante="fantasma">
                      Ver
                    </Boton>
                  </Link>
                </div>
              </div>
            ))}

            <div className="centrado" style={{ marginTop: 10 }}>
              <div className="mono-titulo apagado">
                El mar de las cenizas
              </div>
            </div>
          </div>
        )}
      </Panel>

      {/* -------------------------- Historia ---------------------------- */}
      <Panel titulo="Historia del mundo">
        <p className="apagado">
          Cada victoria en una mazmorra revela un fragmento. Los sellados se
          abren cuando venzas al siguiente enemigo.
        </p>
        <div className="rejilla rejilla--2">
          {fragmentos.map((fragmento) => (
            <button
              key={fragmento.codigo}
              onClick={() => fragmento.desbloqueado && setAbierto(fragmento)}
              style={{
                textAlign: "left",
                cursor: fragmento.desbloqueado ? "pointer" : "default",
                border: "3px solid",
                borderColor: fragmento.desbloqueado
                  ? "var(--violeta)"
                  : "var(--ceniza-500)",
                background: "var(--ceniza-900)",
                color: "var(--hueso)",
                padding: 12,
                opacity: fragmento.desbloqueado ? 1 : 0.5,
                font: "inherit",
              }}
            >
              <div className="fila" style={{ gap: 10 }}>
                <Sprite
                  glifo={fragmento.desbloqueado ? "L" : "?"}
                  tamano="chico"
                  color={
                    fragmento.desbloqueado
                      ? "var(--violeta)"
                      : "var(--ceniza-300)"
                  }
                />
                <div>
                  <div className="mono-titulo" style={{ fontSize: 9 }}>
                    {fragmento.titulo}
                  </div>
                  <div className="apagado pequeno">
                    Nivel {fragmento.nivelMontana} de la montaña
                  </div>
                </div>
              </div>
            </button>
          ))}
        </div>
      </Panel>

      {abierto && (
        <Dialogo titulo={abierto.titulo} onCerrar={() => setAbierto(null)}>
          <p style={{ lineHeight: 1.6 }}>{abierto.cuerpo}</p>
        </Dialogo>
      )}
    </div>
  );
}
