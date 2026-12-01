import { Navigate, Route, Routes } from "react-router-dom";
import { Cargando } from "./componentes/base";
import { Marco } from "./componentes/Marco";
import { useSesion } from "./estado/SesionContexto";
import { CrearAvatar } from "./paginas/CrearAvatar";
import { DetalleObjetivo } from "./paginas/DetalleObjetivo";
import { Eventos } from "./paginas/Eventos";
import { Inventario } from "./paginas/Inventario";
import { Mapa } from "./paginas/Mapa";
import { Mazmorra } from "./paginas/Mazmorra";
import { Montana } from "./paginas/Montana";
import { NuevoObjetivo } from "./paginas/NuevoObjetivo";
import { Objetivos } from "./paginas/Objetivos";
import { PanelPrincipal } from "./paginas/PanelPrincipal";
import { Perfil } from "./paginas/Perfil";
import { Portada } from "./paginas/Portada";
import { Progreso } from "./paginas/Progreso";
import { Refugio } from "./paginas/Refugio";

/** Rutas de Room Mind. Todo lo que no es la portada exige sesion activa. */
export default function App() {
  const { autenticado, cargando, avatar } = useSesion();

  if (cargando) {
    return <Cargando texto="Despertando en la orilla" />;
  }

  if (!autenticado) {
    return (
      <Routes>
        <Route path="/" element={<Portada />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    );
  }

  if (!avatar || !/^(hombre|mujer):/.test(avatar.rasgo)) {
    return (
      <Routes>
        <Route path="/crear-avatar" element={<CrearAvatar />} />
        <Route path="*" element={<Navigate to="/crear-avatar" replace />} />
      </Routes>
    );
  }

  return (
    <Routes>
      <Route path="/" element={<Navigate to="/panel" replace />} />
      <Route path="/crear-avatar" element={<CrearAvatar />} />
      <Route element={<Marco />}>
        <Route path="/panel" element={<PanelPrincipal />} />
        <Route path="/objetivos" element={<Objetivos />} />
        <Route path="/objetivos/nuevo" element={<NuevoObjetivo />} />
        <Route path="/objetivos/:id" element={<DetalleObjetivo />} />
        <Route path="/mazmorra/:id" element={<Mazmorra />} />
        <Route path="/montana" element={<Montana />} />
        <Route path="/mapa" element={<Mapa />} />
        <Route path="/refugio" element={<Refugio />} />
        <Route path="/inventario" element={<Inventario />} />
        <Route path="/progreso" element={<Progreso />} />
        <Route path="/eventos" element={<Eventos />} />
        <Route path="/perfil" element={<Perfil />} />
        <Route path="/perfil/avatar" element={<CrearAvatar editar />} />
      </Route>
      <Route path="*" element={<Navigate to="/panel" replace />} />
    </Routes>
  );
}
