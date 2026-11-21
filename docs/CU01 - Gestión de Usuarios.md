# CU1. Gestión de Usuarios

Gestión de los usuarios del sistema: Director, Docentes, Técnicos y Estudiantes. El **visitante** no es un usuario: no tiene cuenta y solo conversa con el bot (ver `docs/Diseño conceptual.md`).

## Acceso a los comandos

| Nivel | Quién | Comandos |
|---|---|---|
| **Público** | Cualquier remitente, aunque no esté registrado | `REGISTRAR_SOLICITANTE[...]` |
| **Director** (admin) | Usuario con rol `DIRECTOR` | `REGISTRAR_TECNICO[...]` y el resto del CRUD de usuarios |

Los comandos públicos no pasan por la verificación de "remitente registrado". Todos los demás sí. `AYUDA[]` también es público, pero es un comando global del sistema: ver `docs/Comandos globales.md`.

## Entidades involucradas

`rol` y `usuario` (ver `docs/Diseño conceptual.md`).

| Entidad | Campos |
|---|---|
| **rol** | nombre (`DIRECTOR`, `TECNICO`, `DOCENTE`, `ESTUDIANTE`) |
| **usuario** | rol_id, nombre, apellido, correo (único), contrasenia, activo |

## Comandos

Sintaxis: `COMANDO[valor1, valor2]`, solo posicional: el orden lo define la declaración del comando. Un valor vacío (`[3, , "Paz"]`) significa "no enviado" y solo se permite en campos opcionales. Los nombres de los comandos van en español: `VERBO_ENTIDAD`. `[*]` significa "todos".

| Comando | Acceso | Operación | Descripción |
|---|---|---|---|
| `REGISTRAR_SOLICITANTE[rol_id, nombre, apellido, contrasenia]` | Público | Crear | Un docente o estudiante se registra con el correo desde el que escribe |
| `REGISTRAR_TECNICO[nombre, apellido, correo, contrasenia]` | Director | Crear | Registra un técnico (el usuario queda con el rol `TECNICO`) |
| `LISTAR_USUARIO[*]` | Director | Listar | Lista todos los usuarios |
| `MOSTRAR_USUARIO[usuario_id]` | Director | Consultar | Muestra el detalle de un usuario |
| `ACTUALIZAR_USUARIO[usuario_id, ...]` | Director | Modificar | Cambia los datos indicados de un usuario |
| `DESACTIVAR_USUARIO[usuario_id]` | Director | Desactivar | Borrado lógico: pone `activo = false` |
| `LISTAR_ROL[*]` | Director | Listar | Lista los roles disponibles |

### Validaciones de los campos

Solo lo básico: que el campo venga (no nulo) y que sea del tipo correcto. Reglas genéricas en `docs/Comandos globales.md`. Un campo vacío cuenta como ausente. `—` significa que el campo es opcional.

**`REGISTRAR_TECNICO`**

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `nombre` | texto | Sí | El campo 'nombre' es obligatorio. | El campo 'nombre' debe ser un texto entre comillas. |
| `apellido` | texto | Sí | El campo 'apellido' es obligatorio. | El campo 'apellido' debe ser un texto entre comillas. |
| `correo` | correo | Sí | El campo 'correo' es obligatorio. | El campo 'correo' debe ser un correo válido. |
| `contrasenia` | texto | Sí | El campo 'contrasenia' es obligatorio. | El campo 'contrasenia' debe ser un texto entre comillas. |

**`REGISTRAR_SOLICITANTE`**

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `rol_id` | número entero (id del rol) | Sí | El campo 'rol_id' es obligatorio. | El campo 'rol_id' debe ser un número entero. |
| `nombre` | texto | Sí | El campo 'nombre' es obligatorio. | El campo 'nombre' debe ser un texto entre comillas. |
| `apellido` | texto | Sí | El campo 'apellido' es obligatorio. | El campo 'apellido' debe ser un texto entre comillas. |
| `contrasenia` | texto | Sí | El campo 'contrasenia' es obligatorio. | El campo 'contrasenia' debe ser un texto entre comillas. |

**`LISTAR_USUARIO`**: solo recibe `[*]`, no tiene campos.

**`MOSTRAR_USUARIO`** y **`DESACTIVAR_USUARIO`**

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `usuario_id` | número entero | Sí | El campo 'usuario_id' es obligatorio. | El campo 'usuario_id' debe ser un número entero. |

**`ACTUALIZAR_USUARIO`**

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `usuario_id` | número entero | Sí | El campo 'usuario_id' es obligatorio. | El campo 'usuario_id' debe ser un número entero. |
| `nombre` | texto | No | — | El campo 'nombre' debe ser un texto entre comillas. |
| `apellido` | texto | No | — | El campo 'apellido' debe ser un texto entre comillas. |
| `correo` | correo | No | — | El campo 'correo' debe ser un correo válido. |
| `contrasenia` | texto | No | — | El campo 'contrasenia' debe ser un texto entre comillas. |
| `activo` | booleano | No | — | El campo 'activo' debe ser true o false. |

**`LISTAR_ROL`**: solo recibe `[*]`, no tiene campos.

### Ejemplos

```text
REGISTRAR_SOLICITANTE[4, "Ana", "Rojas", "..."]
REGISTRAR_TECNICO["Luis", "Paz", "luis@correo.com", "..."]
LISTAR_USUARIO[*]
MOSTRAR_USUARIO[3]
ACTUALIZAR_USUARIO[3, , "Rojas Pérez"]
DESACTIVAR_USUARIO[3]
```

## Respuestas de error

Estructura: título **Error** y el mensaje. La sintaxis de cada comando se consulta con `AYUDA[*]`.

Además de los mensajes de validación de campos, hay errores de negocio:

| Situación | Mensaje |
|---|---|
| El remitente no tiene el rol del comando (por ejemplo, ejecuta un comando de Director sin serlo) | No tienes permiso para ejecutar este comando. |
| `REGISTRAR_SOLICITANTE` con un `rol_id` distinto de `DOCENTE` (3) o `ESTUDIANTE` (4) | El rol <rol> no es válido. Solo puedes registrarte como DOCENTE (3) o ESTUDIANTE (4). |
| El `correo` ya está registrado | El correo '<correo>' ya está registrado. |
| No existe un usuario con ese `id` | No se encontró el usuario con id <id>. |
| `ACTUALIZAR_USUARIO` sin ningún campo para modificar | Indica al menos un campo para actualizar. |

## Reglas de negocio

- **`REGISTRAR_SOLICITANTE` (público):** crea un usuario con rol `DOCENTE` (3) o `ESTUDIANTE` (4), indicado por su id, con el correo desde el que escribe el remitente, activo al instante y sin verificación de correo.
- **`REGISTRAR_TECNICO` (solo Director):** crea un usuario con rol `TECNICO` con el correo que indica el Director. El rol `DIRECTOR` no se crea por comando.
- `correo` es único; no se admite un correo ya registrado.
- Registrar técnicos, listar, consultar, modificar y desactivar solo lo ejecuta un usuario con rol `DIRECTOR`.
- `DESACTIVAR_USUARIO` no borra la fila: pone `activo = false`. El acceso a los comandos solo verifica el rol, no el estado `activo`.
- Las respuestas nunca incluyen `contrasenia`.

## Decisiones tomadas

- **Contraseña:** se mantiene como parámetro de `REGISTRAR_SOLICITANTE` y `REGISTRAR_TECNICO`. Por correo el remitente se identifica por su dirección, así que la contraseña solo se usará cuando exista el login de la web, y ahí se guardará cifrada.
- **Dos comandos de registro:** `REGISTRAR_SOLICITANTE` (libre, docente o estudiante, con el correo del remitente) y `REGISTRAR_TECNICO` (solo el Director). Reemplazan al antiguo `REGISTRAR_USUARIO`.
- **Rol por id:** los registros guardan la llave foránea del rol por su id fijo (`DIRECTOR` 1, `TECNICO` 2, `DOCENTE` 3, `ESTUDIANTE` 4), que las semillas crean en ese orden; no se consulta la tabla `rol`. Los comandos reciben el rol como **id** (`3`), no como texto; `LISTAR_ROL[*]` muestra los ids.
- **Actualizar:** `ACTUALIZAR_USUARIO` cambia solo los datos del usuario (`nombre`, `apellido`, `correo`, `contrasenia`, `activo`); el rol no se cambia por comando.

## Pendiente de definir (se detalla uno por uno)

- Formato exacto de la respuesta de cada comando (columnas de la tabla en el correo).
