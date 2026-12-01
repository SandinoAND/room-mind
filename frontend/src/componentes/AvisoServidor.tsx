import { useEffect, useState, useSyncExternalStore } from "react";
import { leerEstadoServidor, suscribirEstadoServidor } from "../api/cliente";
import { Barra, Sprite } from "./base";

/** Lo que suele tardar Render en despertar el servidor; solo llena la barra. */
const ESPERA_ESTIMADA_S = 120;

/**
 * Cuadro de dialogo al pie de la pantalla, como en los juegos de rol, que
 * aparece cuando el servidor esta despertando (plan gratuito de Render) y
 * avisa cuando ya respondio. Lee el estado que publica api/cliente.ts.
 */
export function AvisoServidor() {
  const { fase, desde } = useSyncExternalStore(
    suscribirEstadoServidor,
    leerEstadoServidor,
  );
  const ahora = useReloj(fase === "despertando");

  if (fase === "normal") {
    return null;
  }

  const despierto = fase === "listo";
  const segundos = Math.max(0, Math.floor((ahora - desde) / 1000));

  return (
    <>
      <div className="aviso-servidor__hueco" aria-hidden="true" />
      <div className="aviso-servidor" role="status" aria-live="polite">
        <section
          className="pixel-marco pixel-marco--brasa entra aviso-servidor__caja"
          data-fase={fase}
        >
          <h4 className="pixel-marco__titulo">
            {despierto ? "Las brasas ya arden" : "Avivando las brasas"}
          </h4>
          <div className="fila aviso-servidor__cuerpo">
            <Sprite
              glifo={despierto ? "!" : "Zz"}
              tamano="chico"
              color={despierto ? "var(--musgo)" : "var(--oro)"}
              className={despierto ? undefined : "flota"}
            />
            <p className="sin-margen pequeno">
              {despierto
                ? "El servidor despertó. Ya puedes seguir."
                : "El servidor dormía por falta de visitas y está despertando. Puede tardar hasta 2 minutos; no hace falta recargar la página."}
            </p>
          </div>
          {/* El contador cambia cada segundo: se oculta a los lectores de
              pantalla para que no lo anuncien una y otra vez. */}
          <div aria-hidden="true">
            <Barra
              valor={
                despierto
                  ? ESPERA_ESTIMADA_S
                  : Math.min(segundos, ESPERA_ESTIMADA_S * 0.95)
              }
              maximo={ESPERA_ESTIMADA_S}
              variante={despierto ? "preparacion" : "oro"}
              texto={despierto ? "Listo" : formatearTiempo(segundos)}
            />
          </div>
        </section>
      </div>
    </>
  );
}

/** Hora actual, renovada cada segundo mientras `activo` sea verdadero. */
function useReloj(activo: boolean): number {
  const [ahora, setAhora] = useState(() => Date.now());
  useEffect(() => {
    if (!activo) {
      return;
    }
    const actualizar = () => setAhora(Date.now());
    // La primera lectura va en un temporizador para no encadenar renders.
    const primera = setTimeout(actualizar, 0);
    const intervalo = setInterval(actualizar, 1000);
    return () => {
      clearTimeout(primera);
      clearInterval(intervalo);
    };
  }, [activo]);
  return ahora;
}

function formatearTiempo(segundos: number): string {
  const minutos = Math.floor(segundos / 60);
  const resto = String(segundos % 60).padStart(2, "0");
  return `${minutos}:${resto}`;
}
