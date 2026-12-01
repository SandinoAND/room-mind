/**
 * Avatar dibujado pixel a pixel.
 *
 * El personaje se define como una rejilla de 16x16 caracteres donde cada letra
 * es una capa de color. La apariencia que el jugador eligio (piel, cabello,
 * ojos, rasgo) y la clase determinan la paleta, y la etapa visual va agregando
 * equipo encima: hombreras, arma, capa y corona.
 *
 * Asi la evolucion del avatar (HE-02-HU04) es literalmente visible.
 */

const LADO = 16;

/** Silueta base del personaje. */
const BASE = [
  "................",
  "....HHHHHH......",
  "...HHHHHHHH.....",
  "...HHSSSSHH.....",
  "...HSSSSSSH.....",
  "...HSESSESH.....",
  "...HSSSSSSH.....",
  "....SSMMSS......",
  ".....SSSS.......",
  "...CCCCCCCC.....",
  "..CCCCCCCCCC....",
  "..CCCCCCCCCC....",
  "...CCBBBBCC.....",
  "...CCCCCCCC.....",
  "...SS....SS.....",
  "...PP....PP.....",
];

export const TONOS_PIEL: Record<string, string> = {
  claro: "#f2c9a0",
  medio: "#d99f6c",
  trigueno: "#b5784a",
  oscuro: "#7d4a2a",
  ceniza: "#c9b8a8",
};

const COLORES_CABELLO: Record<string, string> = {
  negro: "#1b1b24",
  castano: "#5a3a22",
  rubio: "#e0b85a",
  rojo: "#a83a22",
  blanco: "#e8e3d3",
  azul: "#3a5aa8",
};

const COLORES_OJOS: Record<string, string> = {
  miel: "#c98a3a",
  verde: "#4a8a4a",
  azul: "#3a6ac9",
  gris: "#8a8a9a",
  ambar: "#e0a030",
};

const COLORES_CLASE: Record<string, { tela: string; acento: string }> = {
  rojo: { tela: "#a8342c", acento: "#e3675c" },
  violeta: { tela: "#6f44a0", acento: "#bc8cff" },
  verde: { tela: "#36733f", acento: "#7ee787" },
  ambar: { tela: "#a8752a", acento: "#e3b341" },
  azul: { tela: "#2a5a9a", acento: "#58a6ff" },
};

export interface AparienciaAvatar {
  tonoPiel: string;
  colorCabello: string;
  colorOjos: string;
  rasgo: string;
  estiloVisual: string;
  etapaVisual: number;
}

/** Aplica el equipo que corresponde a la etapa visual alcanzada. */
function construirRejilla(etapa: number, apariencia: string): string[] {
  const [modelo, rasgo = modelo] = apariencia.split(":");
  const rejilla = BASE.map((fila) => fila.split(""));

  const poner = (y: number, x: number, letra: string) => {
    if (y >= 0 && y < LADO && x >= 0 && x < LADO) {
      rejilla[y][x] = letra;
    }
  };

  if (modelo === "mujer") {
    for (let y = 3; y <= 10; y++) {
      poner(y, 2, "H");
      poner(y, 11, "H");
    }
    for (let x = 3; x <= 5; x++) poner(3, x, "H");
    poner(11, 2, "H");
    poner(11, 11, "H");
    poner(9, 5, "A");
    poner(10, 6, "A");
    poner(13, 2, "C");
    poner(13, 11, "C");
  } else if (modelo === "hombre") {
    poner(0, 7, "H");
    poner(0, 8, "H");
    poner(1, 10, "H");
    poner(2, 11, "H");
    poner(3, 5, "H");
    poner(9, 3, "A");
    poner(9, 10, "A");
    poner(10, 4, "A");
    poner(10, 9, "A");
  }

  // Etapa 2: hombreras.
  if (etapa >= 2) {
    poner(9, 2, "A");
    poner(9, 11, "A");
    poner(10, 1, "A");
    poner(10, 12, "A");
  }

  // Etapa 3: baston sujetado con la mano derecha.
  if (etapa >= 3) {
    for (let y = 5; y <= 15; y++) {
      poner(y, 14, "W");
    }
    poner(4, 14, "A");
    poner(10, 13, "S");
  }

  // Etapa 4: capa cayendo desde los hombros, pegada al cuerpo.
  if (etapa >= 4) {
    for (let y = 9; y <= 14; y++) {
      poner(y, 1, "K");
      poner(y, 12, "K");
    }
  }

  // Etapa 5: corona.
  if (etapa >= 5) {
    poner(0, 4, "O");
    poner(0, 6, "O");
    poner(0, 8, "O");
    poner(0, 10, "O");
    poner(1, 4, "O");
    poner(1, 5, "O");
    poner(1, 6, "O");
    poner(1, 7, "O");
    poner(1, 8, "O");
    poner(1, 9, "O");
    poner(1, 10, "O");
  }

  // Rasgos de la cara.
  if (rasgo === "cicatriz") {
    poner(4, 4, "R");
    poner(5, 4, "R");
  }
  if (rasgo === "pecas") {
    poner(6, 4, "R");
    poner(6, 9, "R");
  }
  if (rasgo === "barba") {
    poner(7, 5, "H");
    poner(7, 8, "H");
    poner(8, 5, "H");
    poner(8, 8, "H");
  }
  if (rasgo === "antifaz") {
    for (let x = 4; x <= 9; x++) {
      poner(5, x, "N");
    }
  }

  return rejilla.map((fila) => fila.join(""));
}

export function SpriteAvatar({
  apariencia,
  tamano = 128,
  animado = false,
}: {
  apariencia: AparienciaAvatar;
  tamano?: number;
  animado?: boolean;
}) {
  const piel = TONOS_PIEL[apariencia.tonoPiel] ?? TONOS_PIEL.medio;
  const cabello = COLORES_CABELLO[apariencia.colorCabello] ?? COLORES_CABELLO.castano;
  const ojos = COLORES_OJOS[apariencia.colorOjos] ?? COLORES_OJOS.miel;
  const clase = COLORES_CLASE[apariencia.estiloVisual] ?? COLORES_CLASE.verde;

  const paleta: Record<string, string> = {
    H: cabello,
    S: piel,
    E: ojos,
    M: "#6b3a2a",
    C: clase.tela,
    A: clase.acento,
    B: "#2b2b33",
    P: "#3a3a44",
    W: "#8a7a5a",
    K: "#4a2a3a",
    O: "#e3b341",
    R: "#b5574a",
    N: "#1b1b24",
  };

  const rejilla = construirRejilla(apariencia.etapaVisual, apariencia.rasgo);
  const celdas: Array<{ x: number; y: number; color: string }> = [];

  rejilla.forEach((fila, y) => {
    fila.split("").forEach((letra, x) => {
      const color = paleta[letra];
      if (color) {
        celdas.push({ x, y, color });
      }
    });
  });

  return (
    <svg
      viewBox={`0 0 ${LADO} ${LADO}`}
      width={tamano}
      height={tamano}
      shapeRendering="crispEdges"
      style={{
        imageRendering: "pixelated",
        display: "block",
        animation: animado ? "flotar 1.8s steps(4, end) infinite" : undefined,
      }}
      role="img"
      aria-label="Avatar del jugador"
    >
      {/* Sombra en el piso, para que el personaje no flote en el vacio */}
      <rect x={3} y={15.6} width={10} height={0.4} fill="rgba(0,0,0,0.45)" />
      {celdas.map((celda) => (
        <rect
          key={`${celda.x}-${celda.y}`}
          x={celda.x}
          y={celda.y}
          width={1}
          height={1}
          fill={celda.color}
        />
      ))}
    </svg>
  );
}

/** Marco con fondo para presentar el avatar en paneles y cabeceras. */
export function RetratoAvatar({
  apariencia,
  tamano = 128,
  animado,
}: {
  apariencia: AparienciaAvatar;
  tamano?: number;
  animado?: boolean;
}) {
  return (
    <div
      style={{
        background:
          "linear-gradient(180deg, var(--ceniza-700) 0%, var(--ceniza-900) 100%)",
        border: "4px solid var(--ceniza-500)",
        boxShadow: "0 0 0 4px var(--ceniza-900)",
        padding: 6,
        display: "inline-block",
        lineHeight: 0,
      }}
    >
      <SpriteAvatar apariencia={apariencia} tamano={tamano} animado={animado} />
    </div>
  );
}
