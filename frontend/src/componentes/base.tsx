import type { CSSProperties, ReactNode } from "react";

/**
 * Componentes base del sistema pixel art: paneles, botones, barras, sprites,
 * insignias y dialogos. Todos se apoyan en las clases de estilos/global.css.
 */

// ---------------------------------------------------------------------------
// Panel
// ---------------------------------------------------------------------------

export function Panel({
  titulo,
  children,
  variante,
  estilo,
  className,
}: {
  titulo?: string;
  children: ReactNode;
  variante?: "brasa" | "peligro" | "plano";
  estilo?: CSSProperties;
  className?: string;
}) {
  const clases = [
    "pixel-marco",
    variante ? `pixel-marco--${variante}` : "",
    className ?? "",
  ]
    .filter(Boolean)
    .join(" ");
  return (
    <section className={clases} style={estilo}>
      {titulo && <h4 className="pixel-marco__titulo">{titulo}</h4>}
      {children}
    </section>
  );
}

// ---------------------------------------------------------------------------
// Boton
// ---------------------------------------------------------------------------

export function Boton({
  children,
  onClick,
  variante,
  bloque,
  chico,
  deshabilitado,
  tipo = "button",
  titulo,
}: {
  children: ReactNode;
  onClick?: () => void;
  variante?: "fantasma" | "peligro" | "exito";
  bloque?: boolean;
  chico?: boolean;
  deshabilitado?: boolean;
  tipo?: "button" | "submit";
  titulo?: string;
}) {
  const clases = [
    "pixel-boton",
    variante ? `pixel-boton--${variante}` : "",
    bloque ? "pixel-boton--bloque" : "",
    chico ? "pixel-boton--chico" : "",
  ]
    .filter(Boolean)
    .join(" ");
  return (
    <button
      type={tipo}
      className={clases}
      onClick={onClick}
      disabled={deshabilitado}
      title={titulo}
    >
      {children}
    </button>
  );
}

// ---------------------------------------------------------------------------
// Barra de progreso
// ---------------------------------------------------------------------------

export function Barra({
  valor,
  maximo = 100,
  variante,
  texto,
  alta,
  color,
}: {
  valor: number;
  maximo?: number;
  variante?: "exp" | "preparacion" | "peligro" | "oro";
  texto?: string;
  alta?: boolean;
  color?: string;
}) {
  const porcentaje = maximo <= 0 ? 0 : Math.max(0, Math.min(100, (valor / maximo) * 100));
  return (
    <div className={`barra${alta ? " barra--alta" : ""}`}>
      <div
        className={`barra__relleno${variante ? ` barra__relleno--${variante}` : ""}`}
        style={{ width: `${porcentaje}%`, backgroundColor: color }}
      />
      {texto && <span className="barra__texto">{texto}</span>}
    </div>
  );
}

// ---------------------------------------------------------------------------
// Sprite: un glifo dentro de un cuadro, que es como se dibuja todo aqui
// ---------------------------------------------------------------------------

export function Sprite({
  glifo,
  tamano = "normal",
  color,
  fondo,
  titulo,
  className,
}: {
  glifo: string;
  tamano?: "chico" | "normal" | "grande";
  color?: string;
  fondo?: string;
  titulo?: string;
  className?: string;
}) {
  const clases = [
    "sprite",
    tamano === "grande" ? "sprite--grande" : "",
    tamano === "chico" ? "sprite--chico" : "",
    className ?? "",
  ]
    .filter(Boolean)
    .join(" ");
  return (
    <span
      className={clases}
      style={{ color, backgroundColor: fondo, borderColor: color }}
      title={titulo}
    >
      {glifo}
    </span>
  );
}

// ---------------------------------------------------------------------------
// Insignia
// ---------------------------------------------------------------------------

export function Insignia({
  children,
  variante,
  color,
}: {
  children: ReactNode;
  variante?: "brasa" | "musgo" | "sangre" | "oro" | "cielo" | "violeta";
  color?: string;
}) {
  return (
    <span
      className={`insignia${variante ? ` insignia--${variante}` : ""}`}
      style={color ? { color } : undefined}
    >
      {children}
    </span>
  );
}

// ---------------------------------------------------------------------------
// Campo de formulario
// ---------------------------------------------------------------------------

export function Campo({
  etiqueta,
  children,
  error,
  ayuda,
}: {
  etiqueta: string;
  children: ReactNode;
  error?: string | null;
  ayuda?: string;
}) {
  return (
    <label className="campo">
      <span className="campo__etiqueta">{etiqueta}</span>
      {children}
      {error && <span className="campo__error">{error}</span>}
      {!error && ayuda && <span className="campo__ayuda">{ayuda}</span>}
    </label>
  );
}

// ---------------------------------------------------------------------------
// Dialogo modal
// ---------------------------------------------------------------------------

export function Dialogo({
  titulo,
  children,
  onCerrar,
  variante,
  ancho = 560,
}: {
  titulo: string;
  children: ReactNode;
  onCerrar?: () => void;
  variante?: "brasa" | "peligro";
  ancho?: number;
}) {
  return (
    <div
      style={{
        position: "fixed",
        inset: 0,
        zIndex: 8000,
        background: "rgba(5, 6, 10, 0.82)",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        padding: 20,
        overflowY: "auto",
      }}
      onClick={onCerrar}
    >
      <div
        className="entra"
        style={{ width: "100%", maxWidth: ancho }}
        onClick={(evento) => evento.stopPropagation()}
      >
        <Panel titulo={titulo} variante={variante ?? "brasa"}>
          {children}
          {onCerrar && (
            <div style={{ marginTop: 18, textAlign: "right" }}>
              <Boton variante="fantasma" chico onClick={onCerrar}>
                Cerrar
              </Boton>
            </div>
          )}
        </Panel>
      </div>
    </div>
  );
}

// ---------------------------------------------------------------------------
// Estados vacios y de carga
// ---------------------------------------------------------------------------

export function Cargando({ texto = "Cargando" }: { texto?: string }) {
  return (
    <div className="centrado" style={{ padding: 40 }}>
      <div className="mono-titulo parpadea" style={{ color: "var(--brasa)" }}>
        {texto}...
      </div>
    </div>
  );
}

export function Vacio({
  glifo = "-",
  titulo,
  detalle,
  accion,
}: {
  glifo?: string;
  titulo: string;
  detalle?: string;
  accion?: ReactNode;
}) {
  return (
    <div className="centrado" style={{ padding: "28px 16px" }}>
      <Sprite glifo={glifo} tamano="grande" color="var(--ceniza-300)" />
      <h3 style={{ marginTop: 16 }}>{titulo}</h3>
      {detalle && (
        <p className="apagado" style={{ maxWidth: 440, margin: "0 auto 16px" }}>
          {detalle}
        </p>
      )}
      {accion}
    </div>
  );
}

export function Aviso({
  children,
  variante = "info",
}: {
  children: ReactNode;
  variante?: "info" | "exito" | "error" | "alerta";
}) {
  const colores: Record<string, string> = {
    info: "var(--cielo)",
    exito: "var(--musgo)",
    error: "var(--sangre)",
    alerta: "var(--oro)",
  };
  return (
    <div
      style={{
        border: `3px solid ${colores[variante]}`,
        borderLeftWidth: 10,
        background: "var(--ceniza-900)",
        padding: "10px 14px",
        marginBottom: 14,
        color: "var(--hueso)",
      }}
    >
      {children}
    </div>
  );
}
