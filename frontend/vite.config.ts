import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// El prototipo se publica como sitio estatico, posiblemente bajo un subdirectorio,
// por lo que las rutas de los recursos se generan relativas.
export default defineConfig(({ mode }) => ({
  base: process.env.VITE_MODO_DEMO === "true" ? "./" : "/",
  plugins: [react()],
  build: { outDir: mode === "demo" ? "dist-demo" : "dist" },
}));
