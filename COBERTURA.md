# Cobertura de historias de usuario

Mapa de las 12 épicas y 58 historias del documento *Room Mind - Historias de
Usuario V2* contra lo que está implementado en el código.

Leyenda: **OK** = implementada de extremo a extremo (backend + frontend);
**Parcial** = la regla de negocio está pero falta una pieza de infraestructura.

---

## HE-01 — Gestión de cuenta y perfil (Alta)

| Historia | Estado | Dónde |
|---|---|---|
| HU01 Registro con correo y contraseña | OK | `UsuarioServicio.registrar` · `Portada.tsx`. Valida formato de correo, mínimo 8 caracteres, rechaza correo duplicado, guarda hash bcrypt y genera el avatar inicial |
| HU02 Inicio de sesión | OK | `UsuarioServicio.iniciarSesion` · token JWT con expiración configurable. El error no revela cuál dato falló |
| HU03 Recuperar contraseña | Parcial | `solicitarRecuperacion` / `restablecerPassword`. Token con hash y 30 min de vigencia; falta el envío por correo, hoy se devuelve en la respuesta para probar el flujo |
| HU04 Cerrar sesión | OK | `JwtService.invalidar` con lista negra de tokens |
| HU05 Editar perfil | OK | `actualizarPerfil` · `Perfil.tsx`. Valida unicidad del correo |

## HE-02 — Creación y evolución del avatar (Alta)

| Historia | Estado | Dónde |
|---|---|---|
| HU01 Crear avatar eligiendo apariencia | OK | `AvatarServicio.personalizar` · `CrearAvatar.tsx` con vista previa en tiempo real |
| HU02 Elegir clase o arquetipo | OK | Catálogo `clases_avatar` con 5 clases, cada una con su descripción y su bono |
| HU03 Ver nivel y experiencia | OK | `AvatarServicio.vista` · barra de experiencia permanente en la cabecera |
| HU04 Evolución visual al subir de nivel | OK | Tabla `niveles_evolucion` + `SpriteAvatar.tsx`: 5 etapas visuales que agregan hombreras, bastón, capa y corona |
| HU05 Historial de evolución | OK | `historial_avatar` · sección en `Progreso.tsx` |

## HE-03 — Objetivos como misiones / enemigos (Alta)

| Historia | Estado | Dónde |
|---|---|---|
| HU01 Crear objetivo como misión | OK | `ObjetivoServicio.crear`. Genera el enemigo desde la plantilla de la categoría |
| HU02 Dificultad automática | OK | `calcularDificultad`: combina dificultad base de la categoría, intensidad semanal del plan y horizonte de tiempo. Vista previa antes de guardar |
| HU03 Editar misión | OK | `editar`. El progreso registrado no se altera |
| HU04 Eliminar misión | OK | Borrado lógico, con confirmación, sin recompensas ni efecto en estadísticas |
| HU05 Dividir en sub-misiones | OK | Tareas vinculadas al objetivo, con progreso agregado automático |
| HU06 Marcar como completada | OK | `TareaServicio.completar`, transacción que actualiza tarea, experiencia, inventario y preparación |
| HU07 Lista con filtros por estado | OK | `GET /api/objetivos?estado=` · `Objetivos.tsx` |
| HU08 Fecha límite y alerta de vencimiento | OK | Campo `fechaLimite` + marca `proximoAVencer` + job diario de recordatorios |

## HE-04 — Narrativa y mitología (Media)

| Historia | Estado | Dónde |
|---|---|---|
| HU01 Fragmento de historia al superar una mazmorra | OK | `NarrativaServicio.desbloquearSiguiente`. 6 fragmentos escritos: el mar de las cenizas, los dioses, el dios de las mentiras, el refugio, la cumbre y la primera derrota |
| HU02 Montaña sagrada por niveles | OK | `GET /api/narrativa/montana` · `Montana.tsx` dibuja la ladera de la cumbre al mar |
| HU03 Mapa del mundo | OK | `Mapa.tsx` con coordenadas relativas y detalle al seleccionar |
| HU04 Biografía del enemigo | OK | Generada por plantilla de categoría, visible en el detalle de la misión |

## HE-05 — Sistema de recompensas (Alta)

| Historia | Estado | Dónde |
|---|---|---|
| HU01 Experiencia al completar | OK | `RecompensaServicio.otorgar`, experiencia × multiplicador de dificultad |
| HU02 Subir de nivel | OK | Progresión cuadrática en `Avatar.experienciaParaNivel` |
| HU03 Recibir ítems | OK | 10 ítems en catálogo, entregados en hitos de tareas, victorias, refugio y eventos |
| HU04 Inventario | OK | `Inventario.tsx` con nombre, descripción, origen y rareza |
| HU05 Notificación animada de recompensa | OK | `CompletarTarea.tsx` distingue visualmente experiencia, ítems y logros |
| HU06 Logros e insignias | OK | 9 logros con condiciones por nivel, tareas cumplidas, racha y mazmorras ganadas |

## HE-06 — Seguimiento y visualización del progreso (Media)

| Historia | Estado | Dónde |
|---|---|---|
| HU01 Dashboard | OK | `GET /api/dashboard`: avatar, misiones activas, tareas de hoy, mazmorras abiertas, logros y estadísticas |
| HU02 Barra de progreso constante | OK | En la cabecera de toda la aplicación, se actualiza sin recargar |
| HU03 Estadísticas con filtro de fechas | OK | `GET /api/estadisticas?desde&hasta` |
| HU04 Línea de tiempo de logros | OK | `GET /api/linea-tiempo`, mezcla creaciones, victorias, derrotas y logros |
| HU05 Recordatorios de vencimiento | Parcial | Job programado + notificaciones en la aplicación respetando la antelación configurada; falta el canal push del navegador |

## HE-07 — Configuración y notificaciones (Baja)

| Historia | Estado | Dónde |
|---|---|---|
| HU01 Preferencias de notificaciones | OK | Activar o desactivar por tipo, aplica de inmediato |
| HU02 Tema y sonido | Parcial | Tema claro y oscuro funcionando en toda la interfaz; la preferencia de sonido se guarda y se respeta, pero todavía no hay efectos de audio |

## HE-08 — Ciclo de preparación y mazmorra (Alta)

| Historia | Estado | Dónde |
|---|---|---|
| HU01 Describir objetivo y desglosarlo en tareas | OK | Asistente de 3 pasos. Valida fecha futura y al menos una tarea |
| HU02 Registrar cumplimiento en preparación | OK | Sube el nivel de preparación; dejar vencer un periodo lo reduce |
| HU03 Nivel de preparación y dificultad estimada | OK | `GET /api/objetivos/{id}/preparacion`, con pronóstico y explicación |
| HU04 Entrar a la mazmorra al vencer el plazo | OK | Job que cambia el estado al llegar la fecha; antes del plazo informa cuántos días faltan |
| HU05 Enfrentar y conocer el resultado | OK | `MazmorraServicio.enfrentar`: 5 etapas reveladas una a una, con el detalle de qué factores influyeron |
| HU06 Penalización clara y acotada | OK | Tope de 80 XP, el avatar nunca baja del nivel mínimo, el progreso real no se borra. La clase Guardián reduce el castigo |
| HU07 Reintentar con nuevo plazo | OK | Conserva el historial de intentos y las tareas ya cumplidas |

## HE-09 — Refugio y personajes de apoyo (Media)

| Historia | Estado | Dónde |
|---|---|---|
| HU01 Visitar el refugio | OK | Disponible solo con un objetivo en preparación |
| HU02 Conversar y recibir retroalimentación | OK | 21 diálogos parametrizados por estado del jugador: buen avance, avance bajo, cerca del plazo y tras derrota |
| HU03 Recibir ítems de apoyo | OK | Condicionado a la racha y con límite de días entre entregas |
| HU04 Ver a los caídos | OK | 5 personajes con su historia y el motivo narrativo de su caída |

## HE-10 — Reglas de honestidad y dios de las mentiras (Alta)

| Historia | Estado | Dónde |
|---|---|---|
| HU01 Conocer los requisitos de antemano | OK | `GET /api/tareas/{id}/requisitos`, se muestran antes de registrar nada |
| HU02 Registrar confirmación o evidencia | OK | Confirmación explícita obligatoria, evidencia según categoría, sello de tiempo del servidor, rechazo fuera de la ventana válida |
| HU03 Detección de patrones sospechosos | OK | Tres reglas: ráfaga de registros, cierre inmediato de tarea de largo plazo y cumplimiento masivo retroactivo. Registra sin penalizar |
| HU04 Revisar antes del castigo | OK | Estado "en revisión" con 48 horas de plazo; el usuario confirma o corrige |
| HU05 Evento del dios de las mentiras | OK | Revierte exactamente lo ganado de más, aplica penalización temporal recuperable con 3 tareas honestas, con su escena narrativa |

## HE-11 — Categorización y personalización (Media)

| Historia | Estado | Dónde |
|---|---|---|
| HU01 Asignar categoría al crear | OK | Obligatoria, 5 categorías: estudios, metas económicas, idiomas, habilidades blandas y proyectos personales |
| HU02 Tareas sugeridas por categoría | OK | 17 plantillas, el usuario las acepta, modifica o descarta |
| HU03 Mazmorra y enemigo cambian por categoría | OK | Ambiente, nombre y biografía salen de la plantilla de la categoría |
| HU04 Filtrar objetivos por categoría | OK | `GET /api/objetivos?categoria=` |

## HE-12 — Eventos especiales inesperados (Baja)

| Historia | Estado | Dónde |
|---|---|---|
| HU01 Eventos aleatorios durante la preparación | OK | 5 eventos con probabilidad propia, días mínimos entre apariciones y tope de 3 por semana |
| HU02 Participar y obtener beneficio o reto | OK | Tres tipos de efecto; rechazar nunca penaliza |
| HU03 Historial de eventos | OK | `GET /api/eventos/historial` |

---

## Resumen

| | Historias |
|---|---|
| Implementadas de extremo a extremo | 54 |
| Parciales (falta infraestructura externa: correo, push, audio) | 4 |
| **Total** | **58** |

Las cuatro parciales son HE-01-HU03 (envío de correo), HE-06-HU05 (push del
navegador), HE-07-HU02 (efectos de sonido) y, ligada a ella, la preferencia de
audio. En los cuatro casos la regla de negocio y la interfaz están
implementadas; lo que falta es el canal externo.
