# Despliegue de Room Mind

| Pieza | Servicio | Plan |
|---|---|---|
| Base de datos PostgreSQL | [Neon](https://neon.tech) | Gratis, no vence |
| Backend Spring Boot (Docker) | [Render](https://render.com) | Gratis |
| Frontend React | [Vercel](https://vercel.com) | Gratis (ya existe: `room-mind.vercel.app`) |

> **Orden importante:** primero base de datos, luego backend, y solo al final
> el frontend. Si se fusiona la rama del frontend antes de tener la API en
> línea, la versión de Vercel quedará apuntando a una API inexistente.

### Dónde quedó desplegado

| Pieza | Dónde |
|---|---|
| Base de datos | Neon, proyecto `room-mind` en la organización de Andrés, AWS US West 2 (Oregon), PostgreSQL 17 |
| API | Render, servicio `room-mind-api` (Blueprint `room-mind`): `https://room-mind-api.onrender.com/api` |
| Frontend | Vercel, proyecto `room-mind`: `https://room-mind.vercel.app`, con `VITE_API_URL` en Production y Preview |

---

## 1. Base de datos en Neon

1. Crear cuenta en Neon → **New project** → nombre `room-mind`, región
   *AWS US West 2 (Oregon)*, la misma del backend en Render, para que las
   consultas no crucen el continente.
2. Abrir **Connect**, **desactivar "Connection pooling"** (el backend ya
   trae su propio pool, Hikari, y el driver de PostgreSQL se lleva mejor con
   la conexión directa) y copiar la cadena de conexión. Se ve así, sin
   `-pooler` en el host:
   `postgresql://USUARIO:CLAVE@ep-xxxx.us-west-2.aws.neon.tech/neondb?sslmode=require`
3. Separarla en tres valores para Spring Boot:

| Variable | Valor |
|---|---|
| `ROOMMIND_DB_URL` | `jdbc:postgresql://ep-xxxx.us-west-2.aws.neon.tech/neondb?sslmode=require` |
| `ROOMMIND_DB_USER` | `USUARIO` |
| `ROOMMIND_DB_PASSWORD` | `CLAVE` |

   Ojo: la URL lleva el prefijo `jdbc:`, **no** lleva usuario ni clave, y si
   Neon agrega `&channel_binding=require` hay que quitarlo.

No hay que crear tablas: Hibernate genera el esquema y `DatosIniciales`
siembra los catálogos en el primer arranque.

## 2. Backend en Render

1. Crear cuenta en Render con GitHub y darle acceso al repositorio
   `SandinoAND/room-mind`.
2. **New → Blueprint** → elegir el repositorio. Render lee `render.yaml` y
   propone el servicio `room-mind-api`.
3. Pegar los tres valores de Neon cuando los pida. `ROOMMIND_JWT_SECRETO` se
   genera solo y `SPRING_PROFILES_ACTIVE=postgres` ya viene fijado.
4. **Apply**. La primera compilación tarda unos 5–8 minutos.
5. Comprobar: `https://room-mind-api.onrender.com/api/salud` debe responder
   `"estado": "en linea"`. (La URL exacta aparece en el panel de Render.)

Sin Blueprint también funciona: **New → Web Service** → runtime *Docker*,
*Root Directory* `backend`, *Health check path* `/api/salud`, y las mismas
variables de entorno de `render.yaml`.

**Plan gratuito:** el servicio se duerme tras 15 minutos sin uso y la primera
petición después tarda entre 1 y 2 minutos en despertarlo (la instancia tiene
una décima de CPU; el primer arranque, que crea las tablas y siembra los
catálogos, tardó unos 2 minutos). Antes de una presentación, abrir
`/api/salud` un par de minutos antes. Mientras duerme, los jobs
programados (`TareasProgramadas`) no corren; se ponen al día en su siguiente
ejecución con el servicio despierto.

## 3. Frontend en Vercel

1. En Vercel → proyecto `room-mind` → **Settings → Environment Variables**,
   agregar para *Production* y *Preview*:
   - `VITE_API_URL` = `https://room-mind-api.onrender.com/api`
2. En un PR aparte, cambiar `frontend/vercel.json` a:

   ```json
   {
     "$schema": "https://openapi.vercel.sh/vercel.json",
     "framework": null,
     "installCommand": "npm ci",
     "buildCommand": "npm run build",
     "outputDirectory": "dist",
     "rewrites": [{ "source": "/(.*)", "destination": "/index.html" }]
   }
   ```

   Pasa de la demo (`build:demo`) a la app real y agrega la reescritura de
   rutas que necesita `BrowserRouter` para no dar 404 al recargar. Al
   fusionarlo en `main`, Vercel redespliega solo.
3. Si la URL de Vercel no es `room-mind.vercel.app`, actualizar
   `ROOMMIND_CORS_ORIGENES` en Render.

## Variables de entorno del backend

| Variable | Para qué | Por defecto |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `postgres` en producción | H2 en archivo |
| `ROOMMIND_DB_URL` / `_USER` / `_PASSWORD` | Conexión a PostgreSQL | localhost |
| `ROOMMIND_DB_POOL` | Conexiones simultáneas | `5` |
| `ROOMMIND_JWT_SECRETO` | Firma de los tokens (obligatoria en producción) | clave de desarrollo |
| `ROOMMIND_CORS_ORIGENES` | Orígenes del frontend, separados por coma. Admite comodines con un prefijo fijo en el host, como `https://room-mind-*.vercel.app` para las vistas previas de los PR; un `*` suelto o `https://*.algo` se descartan con un aviso en el log | `room-mind.vercel.app` y `localhost:5173` |
| `PORT` | Puerto HTTP (lo pone Render) | `8080` |

La imagen Docker fija la zona horaria `America/Bogota` (en `JAVA_TOOL_OPTIONS`
del `Dockerfile`): los servidores corren en UTC y los plazos, cierres de
periodo y recordatorios usan la fecha local.

## Volver a la demo sin backend

`npm run build:demo` sigue existiendo. Para publicar de nuevo la demo basta con
volver a poner en `frontend/vercel.json` `"buildCommand": "npm run build:demo"`
y `"outputDirectory": "dist-demo"`.
