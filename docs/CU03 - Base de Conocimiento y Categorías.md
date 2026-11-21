# CU3. Lenguaje Natural, Categorías y Base de Conocimiento

Administración de la **base de conocimiento (FAQ)** que el bot usa para responder, y de las **categorías** que clasifican los tickets. La parte de lenguaje natural (el bot que responde con las FAQ) es el comando `PREGUNTAR_BOT` del CU2: este documento cubre solo la administración. Un cambio en las FAQ activas se refleja de inmediato en las respuestas del bot.

## Acceso

| Nivel | Quién | Comandos |
|---|---|---|
| **Director** (admin) | Usuario activo con rol `DIRECTOR` | CRUD de FAQ y de categorías |

Ningún otro rol puede ejecutar estos comandos.

## Entidades involucradas

`faq` y `categoria` (ver `docs/Diseño conceptual.md`).

| Entidad | Campos |
|---|---|
| **faq** | pregunta, respuesta, activo |
| **categoria** | nombre (único), descripcion (opcional), activo |

La categoría clasifica tickets (`ticket.categoria_id`). Las FAQ no tienen categoría.

## Comandos

Sintaxis: `COMANDO[clave="valor", clave=valor]`. Nombres en español: `VERBO_ENTIDAD`. `[*]` significa "todos".

### FAQ

| Comando | Operación | Descripción |
|---|---|---|
| `LISTAR_FAQ[*]` | Listar | Lista todas las FAQ. Filtro opcional: `activo` |
| `MOSTRAR_FAQ[id]` | Consultar | Muestra el detalle de una FAQ |
| `REGISTRAR_FAQ[pregunta, respuesta]` | Crear | Crea una FAQ activa |
| `ACTUALIZAR_FAQ[id, ...]` | Modificar | Cambia los datos indicados |
| `DESACTIVAR_FAQ[id]` | Desactivar | Borrado lógico: pone `activo = false` |

### Categorías

| Comando | Operación | Descripción |
|---|---|---|
| `LISTAR_CATEGORIA[*]` | Listar | Lista todas las categorías. Filtro opcional: `activo` |
| `MOSTRAR_CATEGORIA[id]` | Consultar | Muestra el detalle de una categoría |
| `REGISTRAR_CATEGORIA[nombre, descripcion]` | Crear | Crea una categoría activa (`descripcion` es opcional) |
| `ACTUALIZAR_CATEGORIA[id, ...]` | Modificar | Cambia los datos indicados |
| `DESACTIVAR_CATEGORIA[id]` | Desactivar | Borrado lógico: pone `activo = false` |

### Validaciones de los campos

Solo lo básico: que el campo venga (no nulo) y que sea del tipo correcto. Reglas genéricas en `docs/Comandos globales.md`. Un campo vacío cuenta como ausente. `—` significa que el campo es opcional.

**`REGISTRAR_FAQ`**

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `pregunta` | texto | Sí | El campo 'pregunta' es obligatorio. | El campo 'pregunta' debe ser un texto entre comillas. |
| `respuesta` | texto | Sí | El campo 'respuesta' es obligatorio. | El campo 'respuesta' debe ser un texto entre comillas. |

**`ACTUALIZAR_FAQ`**

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `id` | número entero | Sí | El campo 'id' es obligatorio. | El campo 'id' debe ser un número entero. |
| `pregunta` | texto | No | — | El campo 'pregunta' debe ser un texto entre comillas. |
| `respuesta` | texto | No | — | El campo 'respuesta' debe ser un texto entre comillas. |
| `activo` | booleano | No | — | El campo 'activo' debe ser true o false. |

**`REGISTRAR_CATEGORIA`**

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `nombre` | texto | Sí | El campo 'nombre' es obligatorio. | El campo 'nombre' debe ser un texto entre comillas. |
| `descripcion` | texto | No | — | El campo 'descripcion' debe ser un texto entre comillas. |

**`ACTUALIZAR_CATEGORIA`**

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `id` | número entero | Sí | El campo 'id' es obligatorio. | El campo 'id' debe ser un número entero. |
| `nombre` | texto | No | — | El campo 'nombre' debe ser un texto entre comillas. |
| `descripcion` | texto | No | — | El campo 'descripcion' debe ser un texto entre comillas. |
| `activo` | booleano | No | — | El campo 'activo' debe ser true o false. |

**`LISTAR_FAQ` y `LISTAR_CATEGORIA`**: usan `[*]` para listar todo, o el filtro opcional `activo` en lugar del `*`.

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `activo` | booleano | No | — | El campo 'activo' debe ser true o false. |

**`MOSTRAR_FAQ`, `DESACTIVAR_FAQ`, `MOSTRAR_CATEGORIA` y `DESACTIVAR_CATEGORIA`**

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `id` | número entero | Sí | El campo 'id' es obligatorio. | El campo 'id' debe ser un número entero. |

### Ejemplos

```text
LISTAR_FAQ[*]
LISTAR_FAQ[activo=true]
REGISTRAR_FAQ[pregunta="Olvidé mi contraseña", respuesta="Pulsa 'Olvidé mi contraseña' e ingresa tu correo institucional."]
ACTUALIZAR_FAQ[id=2, respuesta="Texto nuevo de la respuesta"]
DESACTIVAR_FAQ[id=2]

LISTAR_CATEGORIA[*]
REGISTRAR_CATEGORIA[nombre="Acceso y Cuentas", descripcion="Problemas de inicio de sesión"]
ACTUALIZAR_CATEGORIA[id=1, descripcion="Cuenta bloqueada o contraseña"]
DESACTIVAR_CATEGORIA[id=1]
```

## Respuestas de error

Estructura: título **Error**, el mensaje y la línea `Uso:` con la sintaxis del comando.

| Comando | Línea `Uso:` |
|---|---|
| `LISTAR_FAQ` / `LISTAR_CATEGORIA` | `LISTAR_FAQ[*]` o `LISTAR_FAQ[activo: booleano]` (igual para categorías) |
| `MOSTRAR_FAQ` / `DESACTIVAR_FAQ` | `MOSTRAR_FAQ[id: entero]` (igual para `DESACTIVAR` y para categorías) |
| `REGISTRAR_FAQ` | `REGISTRAR_FAQ[pregunta: texto, respuesta: texto]` |
| `ACTUALIZAR_FAQ` | `ACTUALIZAR_FAQ[id: entero, pregunta, respuesta, activo]` |
| `REGISTRAR_CATEGORIA` | `REGISTRAR_CATEGORIA[nombre: texto, descripcion: texto]` |
| `ACTUALIZAR_CATEGORIA` | `ACTUALIZAR_CATEGORIA[id: entero, nombre, descripcion, activo]` |

Además de los mensajes de validación de campos, hay errores de negocio:

| Situación | Mensaje |
|---|---|
| El remitente no es un Director activo | No tienes permiso para ejecutar este comando. |
| No existe una FAQ con ese `id` | No se encontró la FAQ con id <id>. |
| Ya existe una FAQ con esa `pregunta` (sin distinguir mayúsculas) | Ya existe una FAQ con esa pregunta. |
| No existe una categoría con ese `id` | No se encontró la categoría con id <id>. |
| Ya existe una categoría con ese `nombre` (sin distinguir mayúsculas) | Ya existe una categoría con el nombre '<nombre>'. |
| `ACTUALIZAR_FAQ` o `ACTUALIZAR_CATEGORIA` sin ningún campo para modificar | Indica al menos un campo para actualizar. |

## Reglas de negocio

- Solo un usuario activo con rol `DIRECTOR` ejecuta estos comandos.
- `pregunta` de la FAQ y `nombre` de la categoría son únicos, sin distinguir mayúsculas.
- `DESACTIVAR_*` no borra la fila: pone `activo = false`.
- El bot responde solo con las FAQ **activas**: desactivar una FAQ la quita de las respuestas del bot.
- Una categoría inactiva no se puede asignar a tickets nuevos; los tickets que ya la tienen la conservan.
- Una FAQ nueva queda activa y se usa en las respuestas del bot desde la siguiente consulta.

## Decisiones tomadas

- **Alcance:** el CU3 solo administra FAQ y categorías. No hay clasificación automática de categorías por el modelo de lenguaje. La categoría de un ticket la asigna el técnico a mano (por eso `ticket.categoria_id` es opcional); ese comando se define en el CU4.
- **Permisos:** solo el Director administra FAQ y categorías.

## Pendiente de definir

- Formato exacto de la respuesta de cada comando (columnas de la tabla en el correo).
- Límite de FAQ activas: el bot envía todas las FAQ activas al modelo en cada consulta, así que un número muy alto de FAQ aumenta el costo y puede degradar las respuestas.
