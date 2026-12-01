# Room Mind

Aplicativo web gamificado de gestión de objetivos personales. Convierte cada
meta en una misión con un enemigo propio: el jugador atraviesa una fase de
preparación cumpliendo tareas y, al vencer el plazo, enfrenta la mazmorra de su
objetivo.

Proyecto académico de GPI — Equipo Dinamita.

---

## Qué hay en este repositorio

```
Room Mind/
├─ backend/        API REST en Java 21 + Spring Boot 3 (arquitectura por capas con DDD)
├─ frontend/       Aplicación web en React 19 + TypeScript + Vite (estética pixel art)
├─ README.md       Este archivo
└─ COBERTURA.md    Mapa de historias de usuario implementadas
```

---

## Cómo ejecutarlo

> Para publicarlo en internet (Neon + Render + Vercel) ver
> [DESPLIEGUE.md](DESPLIEGUE.md).

### 1. Backend

Requisitos: **JDK 21** y **Maven 3.9+** (o abrir la carpeta `backend/` en
IntelliJ / VS Code y dejar que el IDE descargue las dependencias).

```bash
cd backend
mvn spring-boot:run
```

La API queda en `http://localhost:8080/api`. Para comprobar que arrancó:
`http://localhost:8080/api/salud`.

Por defecto usa **H2 en archivo** (`backend/datos/roommind.mv.db`), así que no
hay que instalar ninguna base de datos para probarlo. La consola de la base
queda en `http://localhost:8080/h2` (JDBC URL `jdbc:h2:file:./datos/roommind`,
usuario `roommind`, contraseña `roommind`).

La primera vez que arranca, el componente `DatosIniciales` carga todos los
catálogos: clases de avatar, niveles de dificultad, las cinco categorías de
objetivo, ítems, logros, los fragmentos de la historia del mundo, los
personajes del refugio con sus diálogos, la galería de caídos, los eventos
especiales y las tareas sugeridas por categoría.

#### Cambiar a PostgreSQL o MySQL

Las dos bases ya están declaradas como dependencias y configuradas como
perfiles. Solo hay que crear la base vacía y arrancar con el perfil:

```bash
# PostgreSQL
mvn spring-boot:run -Dspring-boot.run.profiles=postgres

# MySQL / MariaDB
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

Las credenciales se pueden sobreescribir con variables de entorno:
`ROOMMIND_DB_URL`, `ROOMMIND_DB_USER`, `ROOMMIND_DB_PASSWORD`. El esquema lo
genera Hibernate (`ddl-auto: update`), y los catálogos se siembran solos.

En producción también conviene fijar `ROOMMIND_JWT_SECRETO`.

### 2. Frontend

Requisitos: **Node.js 20+**.

```bash
cd frontend
npm install
npm run dev
```

Queda en `http://localhost:5173`. Si el backend corre en otra dirección, se
indica con un archivo `frontend/.env.local`:

```
VITE_API_URL=http://localhost:8080/api
```

Para generar la versión de producción: `npm run build` (sale en `dist/`).

### 3. Prototipo sin backend

El mismo código puede ejecutarse con un backend simulado en memoria, que es lo
que se publicó como prototipo navegable para el equipo:

```bash
cd frontend
VITE_MODO_DEMO=true npm run dev
```

En Windows (PowerShell):

```powershell
cd frontend
$env:VITE_MODO_DEMO="true"; npm run dev
```

En ese modo se entra con cualquier correo y contraseña, y los datos salen de
`src/api/simulado.ts`.

---

## Arquitectura

### Backend

Organizado por **módulos de dominio**, no por capas técnicas. Cada módulo
contiene su entidad, su repositorio, su servicio y su controlador:

| Paquete | Qué resuelve | Épicas |
|---|---|---|
| `usuario` | Cuenta, perfil, preferencias | HE-01, HE-07 |
| `avatar` | Avatar, nivel, evolución visual, historial | HE-02 |
| `catalogo` | Catálogos parametrizables (clases, dificultades, categorías, ítems, logros, lore, NPC, eventos) | transversal |
| `objetivo` | Misiones, tareas, preparación y mazmorra | HE-03, HE-08, HE-11 |
| `recompensa` | Experiencia, ítems, inventario, logros | HE-05 |
| `narrativa` | Historia del mundo, montaña sagrada, mapa | HE-04 |
| `refugio` | Personajes de apoyo, diálogos, caídos | HE-09 |
| `honestidad` | Reglas de cumplimiento, sospechas, dios de las mentiras | HE-10 |
| `evento` | Eventos especiales | HE-12 |
| `progreso` | Dashboard, estadísticas, línea de tiempo, notificaciones | HE-06 |
| `shared` / `config` | JWT, errores, CORS, jobs programados, datos iniciales | transversal |

Decisiones que vale la pena conocer:

- **Autenticación propia con JWT HMAC-SHA256**, implementada sobre la
  criptografía del JDK (`JwtService`), con un filtro servlet que publica el
  `usuarioId` como atributo de la petición. Se usa `spring-security-crypto`
  solo para el hash bcrypt de las contraseñas, sin activar la cadena de filtros
  de Spring Security.
- **`RecompensaServicio` es el único punto por el que pasa la experiencia.** Así
  la subida de nivel, la evolución visual del avatar, los logros y las
  notificaciones ocurren igual venga la recompensa de una tarea, de una
  mazmorra, del refugio o de un evento.
- **La mazmorra se resuelve en el backend por etapas**, a partir del nivel de
  preparación, el nivel del avatar, el bono de la clase y los ítems equipados.
  No hay combate por turnos manual, y el resultado siempre se devuelve con la
  explicación de qué factores influyeron.
- **El borrado de objetivos es lógico**, nunca físico.
- **Las reglas de honestidad no castigan al detectar**: registran una sospecha
  con su motivo y su evidencia, notifican al usuario y le dan 48 horas para
  confirmar o corregir. Solo entonces se dispara el evento del dios de las
  mentiras, que revierte exactamente lo que se ganó de más.
- **Jobs programados** (`TareasProgramadas`) cierran los periodos vencidos,
  abren las mazmorras cuyo plazo llegó, resuelven las revisiones sin respuesta
  y envían los recordatorios de fecha límite.

### Frontend

```
src/
├─ api/          cliente HTTP, tipos y backend simulado del prototipo
├─ estado/       contexto de sesión (usuario, avatar, tema)
├─ estilos/      sistema de diseño pixel art
├─ componentes/  paneles, botones, barras, sprites, diálogos, marco de la app
└─ paginas/      una por sección de la aplicación
```

El avatar no es una imagen: se dibuja píxel a píxel en SVG
(`componentes/SpriteAvatar.tsx`) a partir de una rejilla de 16×16. La apariencia
elegida define la paleta y la etapa visual va agregando equipo encima
—hombreras, bastón, capa y corona—, de modo que la evolución del personaje se
ve de verdad.

El sistema de diseño vive en `estilos/global.css`: paleta del mar de las
cenizas, bordes duros sin radio, sombras sin difuminar, tipografías
*Press Start 2P* y *VT323*, animaciones por pasos y una capa de líneas de
barrido tipo monitor viejo.

---

## Endpoints principales

| Método | Ruta | Qué hace |
|---|---|---|
| POST | `/api/usuarios/registro` | Crea la cuenta y genera el avatar inicial |
| POST | `/api/usuarios/login` | Devuelve el token JWT |
| POST | `/api/usuarios/logout` | Invalida el token |
| POST | `/api/usuarios/recuperar-password` | Genera el enlace de recuperación (30 min) |
| GET/PUT | `/api/avatares/me` | Consulta y personaliza el avatar |
| GET | `/api/catalogos` | Todos los catálogos en una llamada |
| POST | `/api/objetivos` | Crea la misión con su plan de tareas |
| POST | `/api/objetivos/dificultad` | Calcula la dificultad antes de guardar |
| GET | `/api/objetivos?estado=&categoria=` | Listado con filtros |
| GET | `/api/objetivos/{id}/preparacion` | Nivel de preparación y dificultad estimada |
| GET | `/api/tareas/{id}/requisitos` | Requisitos antes de dar una tarea por cumplida |
| PATCH | `/api/tareas/{id}/completar` | Registra el cumplimiento y entrega la recompensa |
| GET | `/api/objetivos/{id}/mazmorra` | Estado de la puerta de la mazmorra |
| POST | `/api/objetivos/{id}/mazmorra/enfrentar` | Resuelve el enfrentamiento |
| POST | `/api/objetivos/{id}/reintento` | Abre un nuevo ciclo de preparación |
| GET | `/api/dashboard` | Panel principal agregado |
| GET | `/api/narrativa/montana` | La montaña sagrada |
| GET | `/api/refugio` | Escena del refugio |
| POST | `/api/refugio/personajes/{codigo}/conversar` | Diálogo y posible entrega de ítem |
| GET | `/api/honestidad/sospechas/pendientes` | Revisiones abiertas |
| POST | `/api/honestidad/sospechas/{id}/revisar` | Confirma o corrige el registro |
| GET | `/api/eventos/pendiente` | Evalúa si apareció un evento especial |

---

## Estado del MVP

Las 12 épicas tienen implementación funcional de extremo a extremo. El detalle
historia por historia está en `COBERTURA.md`.

Lo que queda pendiente para una versión siguiente:

- Envío real del correo de recuperación (hoy el token se devuelve en la
  respuesta para poder probar el flujo sin servidor de correo).
- Notificaciones push del navegador; por ahora son notificaciones dentro de la
  aplicación.
- Efectos de sonido: la preferencia ya se guarda y se respeta, pero todavía no
  hay audio.
- Pruebas automatizadas (el `pom.xml` ya incluye `spring-boot-starter-test`).
- Panel de administración para que el equipo edite los catálogos desde la
  interfaz; hoy se editan en base de datos o en `DatosIniciales`.
