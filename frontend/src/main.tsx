import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { BrowserRouter, MemoryRouter } from "react-router-dom";
import App from "./App";
import { AvisoServidor } from "./componentes/AvisoServidor";
import { ProveedorSesion } from "./estado/SesionContexto";
import "./estilos/global.css";

// El prototipo publicado se sirve como archivos estaticos dentro de un marco,
// sin un servidor que reescriba rutas: alli la navegacion vive en memoria.
const Enrutador =
  import.meta.env.VITE_MODO_DEMO === "true" ? MemoryRouter : BrowserRouter;

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <Enrutador>
      <ProveedorSesion>
        <App />
        <AvisoServidor />
      </ProveedorSesion>
    </Enrutador>
  </StrictMode>,
);
