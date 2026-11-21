# CU1. Gestión de Usuarios

Gestión de los usuarios del sistema: Director, Docentes, Técnicos y Estudiantes. El **visitante** no es un usuario: no tiene cuenta y solo conversa con el bot (ver `docs/Diseño conceptual.md`).

## Acceso a los comandos

| Nivel | Quién | Comandos |
|---|---|---|
| **Público** | Cualquier remitente, aunque no esté registrado | `REGISTRAR_USUARIO[...]` (autorregistro) |
| **Director** (admin) | Usuario activo con rol `DIRECTOR` | CRUD completo de usuarios |

Los comandos públicos no pasan por la verificación de "remitente registrado". Todos los demás sí. `AYUDA[]` también es público, pero es un comando global del sistema: ver `docs/Comandos globales.md`.

## Entidades involucradas

`rol` y `usuario` (ver `docs/Diseño conceptual.md`).

| Entidad | Campos |
|---|---|
| **rol** | nombre (`DIRECTOR`, `TECNICO`, `DOCENTE`, `ESTUDIANTE`) |
| **usuario** | rol_id, nombre, apellido, correo (único), contrasenia, activo |

## Comandos

Sintaxis: `COMANDO[clave="valor", clave=valor]`. Los nombres de los comandos van en español: `VERBO_ENTIDAD`. `[*]` significa "todos".

| Comando | Acceso | Operación | Descripción |
|---|---|---|---|
| `REGISTRAR_USUARIO[...]` | Público | Crear | Autorregistro de un Docente o Estudiante. El Director puede crear cualquier rol |
| `LISTAR_USUARIO[*]` | Director | Listar | Lista todos los usuarios. Filtros opcionales: `rol`, `activo` |
| `MOSTRAR_USUARIO[id]` | Director | Consultar | Muestra el detalle de un usuario |
| `ACTUALIZAR_USUARIO[id, ...]` | Director | Modificar | Cambia los datos indicados de un usuario |
| `DESACTIVAR_USUARIO[id]` | Director | Desactivar | Borrado lógico: pone `activo = false` |
| `LISTAR_ROL[*]` | Director | Listar | Lista los roles disponibles |

### Validaciones de los campos

Solo lo básico: que el campo venga (no nulo) y que sea del tipo correcto. Reglas genéricas en `docs/Comandos globales.md`. Un campo vacío cuenta como ausente. `—` significa que el campo es opcional.

**`REGISTRAR_USUARIO`**

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `rol` | texto | Sí | El campo 'rol' es obligatorio. | El campo 'rol' debe ser un texto entre comillas. |
| `nombre` | texto | Sí | El campo 'nombre' es obligatorio. | El campo 'nombre' debe ser un texto entre comillas. |
| `apellido` | texto | Sí | El campo 'apellido' es obligatorio. | El campo 'apellido' debe ser un texto entre comillas. |
| `correo` | correo | Solo si lo ejecuta un Director (en el autorregistro se toma del remitente) | El campo 'correo' es obligatorio. | El campo 'correo' debe ser un correo válido. |
| `contrasenia` | texto | Sí | El campo 'contrasenia' es obligatorio. | El campo 'contrasenia' debe ser un texto entre comillas. |

**`LISTAR_USUARIO`**: usa `[*]` para listar todos, o filtros opcionales en lugar de `*`.

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `rol` | texto | No | — | El campo 'rol' debe ser un texto entre comillas. |
| `activo` | booleano | No | — | El campo 'activo' debe ser true o false. |

**`MOSTRAR_USUARIO`** y **`DESACTIVAR_USUARIO`**

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `id` | número entero | Sí | El campo 'id' es obligatorio. | El campo 'id' debe ser un número entero. |

**`ACTUALIZAR_USUARIO`**

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `id` | número entero | Sí | El campo 'id' es obligatorio. | El campo 'id' debe ser un número entero. |
| `rol` | texto | No | — | El campo 'rol' debe ser un texto entre comillas. |
| `nombre` | texto | No | — | El campo 'nombre' debe ser un texto entre comillas. |
| `apellido` | texto | No | — | El campo 'apellido' debe ser un texto entre comillas. |
| `correo` | correo | No | — | El campo 'correo' debe ser un correo válido. |
| `contrasenia` | texto | No | — | El campo 'contrasenia' debe ser un texto entre comillas. |
| `activo` | booleano | No | — | El campo 'activo' debe ser true o false. |

**`LISTAR_ROL`**: solo recibe `[*]`, no tiene campos.

### Ejemplos

```text
REGISTRAR_USUARIO[rol="ESTUDIANTE", nombre="Ana", apellido="Rojas", contrasenia="..."]
REGISTRAR_USUARIO[rol="TECNICO", nombre="Luis", apellido="Paz", correo="luis@correo.com", contrasenia="..."]
LISTAR_USUARIO[*]
LISTAR_USUARIO[rol="DOCENTE", activo=true]
MOSTRAR_USUARIO[id=3]
ACTUALIZAR_USUARIO[id=3, apellido="Rojas Pérez"]
DESACTIVAR_USUARIO[id=3]
```

## Respuestas de error

Estructura: título **Error**, el mensaje y la línea `Uso:` con la sintaxis del comando.

| Comando | Línea `Uso:` |
|---|---|
| `REGISTRAR_USUARIO` | `REGISTRAR_USUARIO[rol: texto, nombre: texto, apellido: texto, contrasenia: texto]` (el Director agrega `correo: correo`) |
| `LISTAR_USUARIO` | `LISTAR_USUARIO[*]` o `LISTAR_USUARIO[rol: texto, activo: booleano]` |
| `MOSTRAR_USUARIO` | `MOSTRAR_USUARIO[id: entero]` |
| `ACTUALIZAR_USUARIO` | `ACTUALIZAR_USUARIO[id: entero, rol, nombre, apellido, correo, contrasenia, activo]` |
| `DESACTIVAR_USUARIO` | `DESACTIVAR_USUARIO[id: entero]` |
| `LISTAR_ROL` | `LISTAR_ROL[*]` |

Además de los mensajes de validación de campos, hay errores de negocio:

| Situación | Mensaje |
|---|---|
| El remitente no es un Director activo y ejecuta un comando de Director | No tienes permiso para ejecutar este comando. |
| El `rol` no existe | El rol '<rol>' no existe. Roles válidos: DIRECTOR, TECNICO, DOCENTE, ESTUDIANTE. |
| Un remitente que no es Director intenta registrarse como `TECNICO` o `DIRECTOR` | Solo puedes registrarte como DOCENTE o ESTUDIANTE. |
| Un remitente que no es Director indica un `correo` distinto al suyo | Solo puedes registrarte con tu propio correo. |
| El `correo` ya está registrado | El correo '<correo>' ya está registrado. |
| No existe un usuario con ese `id` | No se encontró el usuario con id <id>. |
| `ACTUALIZAR_USUARIO` sin ningún campo para modificar | Indica al menos un campo para actualizar. |
| `ACTUALIZAR_USUARIO` cambia el `rol` de un usuario con tickets asignados | No puedes cambiar el rol de un usuario con tickets asignados. |
| Un Director intenta desactivarse a sí mismo | No puedes desactivarte a ti mismo. |
| Se intenta dejar el sistema sin Directores activos | No puedes dejar el sistema sin Directores activos. |

## Reglas de negocio

- **Autorregistro (público):** quien no está registrado solo puede crear un usuario con rol `DOCENTE` o `ESTUDIANTE`. Los roles `TECNICO` y `DIRECTOR` solo los crea un Director.
- `correo` es único; no se admite un correo ya registrado.
- En el autorregistro el `correo` es el del remitente del mensaje. Solo un Director puede registrar un usuario con otro correo.
- `rol` debe ser uno de los 4 roles existentes.
- El resto de comandos (listar, consultar, modificar, desactivar) solo los ejecuta un usuario activo con rol `DIRECTOR`.
- `DESACTIVAR_USUARIO` no borra la fila: pone `activo = false`. Un usuario inactivo no puede iniciar sesión ni ejecutar comandos.
- Un Director no puede desactivarse a sí mismo ni dejar el sistema sin Directores activos.
- No se puede cambiar el `rol` de un usuario que tenga tickets asignados (alguna `asignacion` con `estado = activa`).
- Las respuestas nunca incluyen `contrasenia`.

## Decisiones tomadas

- **Contraseña:** se mantiene como parámetro de `REGISTRAR_USUARIO`. Por correo el remitente se identifica por su dirección, así que la contraseña solo se usará cuando exista el login de la web, y ahí se guardará cifrada.
- **Autorregistro:** el correo del nuevo usuario se toma del remitente del mensaje (no se acepta otro), y el usuario queda activo al instante, sin verificación de correo.
- **Cambio de rol:** el Director no puede cambiar el rol de un usuario con tickets asignados.

## Pendiente de definir (se detalla uno por uno)

- Formato exacto de la respuesta de cada comando (columnas de la tabla en el correo).
