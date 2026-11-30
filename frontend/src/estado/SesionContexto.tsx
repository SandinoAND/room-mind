import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import { api, guardarToken, leerToken } from "../api/cliente";
import type { Avatar, Sesion, Usuario } from "../api/tipos";

/**
 * Estado de sesion compartido por toda la aplicacion: usuario, avatar y
 * preferencias. Tambien aplica el tema elegido al documento (HE-07-HU02).
 */
interface EstadoSesion {
  usuario: Usuario | null;
  avatar: Avatar | null;
  cargando: boolean;
  autenticado: boolean;
  entrar: (sesion: Sesion) => Promise<void>;
  salir: () => Promise<void>;
  refrescar: () => Promise<void>;
  setUsuario: (usuario: Usuario) => void;
  setAvatar: (avatar: Avatar) => void;
}

const Contexto = createContext<EstadoSesion | null>(null);

export function ProveedorSesion({ children }: { children: ReactNode }) {
  const [usuario, setUsuarioEstado] = useState<Usuario | null>(null);
  const [avatar, setAvatarEstado] = useState<Avatar | null>(null);
  const [cargando, setCargando] = useState(true);

  const refrescar = useCallback(async () => {
    if (!leerToken()) {
      setUsuarioEstado(null);
      setAvatarEstado(null);
      setCargando(false);
      return;
    }
    try {
      const [datosUsuario, datosAvatar] = await Promise.all([
        api.get<Usuario>("/usuarios/me"),
        api.get<Avatar>("/avatares/me"),
      ]);
      setUsuarioEstado(datosUsuario);
      setAvatarEstado(datosAvatar);
    } catch {
      // Token invalido o expirado: se limpia la sesion.
      guardarToken(null);
      setUsuarioEstado(null);
      setAvatarEstado(null);
    } finally {
      setCargando(false);
    }
  }, []);

  useEffect(() => {
    void refrescar();
  }, [refrescar]);

  // El tema se aplica al elemento raiz para que afecte toda la interfaz.
  useEffect(() => {
    const tema = usuario?.tema === "CLARO" ? "claro" : "oscuro";
    document.documentElement.setAttribute("data-tema", tema);
  }, [usuario?.tema]);

  const entrar = useCallback(
    async (sesion: Sesion) => {
      guardarToken(sesion.token);
      setCargando(true);
      await refrescar();
    },
    [refrescar],
  );

  const salir = useCallback(async () => {
    try {
      await api.post("/usuarios/logout");
    } catch {
      // Si el servidor no responde, la sesion local se cierra igual.
    }
    guardarToken(null);
    setUsuarioEstado(null);
    setAvatarEstado(null);
  }, []);

  const valor = useMemo<EstadoSesion>(
    () => ({
      usuario,
      avatar,
      cargando,
      autenticado: usuario !== null,
      entrar,
      salir,
      refrescar,
      setUsuario: setUsuarioEstado,
      setAvatar: setAvatarEstado,
    }),
    [usuario, avatar, cargando, entrar, salir, refrescar],
  );

  return <Contexto.Provider value={valor}>{children}</Contexto.Provider>;
}

export function useSesion(): EstadoSesion {
  const contexto = useContext(Contexto);
  if (!contexto) {
    throw new Error("useSesion debe usarse dentro de ProveedorSesion");
  }
  return contexto;
}
