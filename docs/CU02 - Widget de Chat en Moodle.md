# CU2. Integrar Widget de Chat en Moodle

El widget de chat de Moodle se **simula por correo**: no hay API REST ni HTTP para este caso de uso. La conversación con el bot se hace enviando comandos por correo, y el bot responde por correo. No se guarda ningún dato de Moodle (esa integración queda para después).

## Acceso

| Nivel | Quién | Comando |
|---|---|---|
| **Público** | Cualquier remitente, registrado o no (visitante) | `PREGUNTAR_BOT[...]`, `BOT_RESOLVER[...]` |

El visitante conversa con el bot sin tener cuenta. Solo cuando la conversación se escala a un ticket hace falta ser un usuario registrado con rol `DOCENTE` o `ESTUDIANTE` (ver CU4).

## Entidades involucradas

`conversacion`, `mensaje` y `faq` (ver `docs/Diseño conceptual.md`).

| Entidad | Uso en este caso de uso |
|---|---|
| **conversacion** | Una por cada charla con el bot. Guarda el correo del remitente (`correo_remitente`), no un usuario, y su `estado` (`abierta`, `resuelta`, `escalada`) |
| **mensaje** | Cada pregunta y cada respuesta. `emisor` guarda el rol de quien escribe: `visitante`, `docente`, `estudiante` o `tecnico`; `bot` para la respuesta |
| **faq** | Base de conocimiento que el bot consulta para responder (solo lectura aquí) |

## Comando

Sintaxis: `COMANDO[clave="valor", clave=valor]`. Nombres en español: `VERBO_ENTIDAD`.

| Comando | Acceso | Descripción |
|---|---|---|
| `PREGUNTAR_BOT[nueva, texto]` | Público | Envía una pregunta al bot. `nueva=true` abre una conversación nueva; `nueva=false` continúa la última conversación de ese remitente |
| `BOT_RESOLVER[conversacion]` | Público | Marca una conversación como resuelta por el bot. Solo cambia `conversacion.estado` |

### Parámetros

| Parámetro | Tipo | Obligatorio | Descripción |
|---|---|---|---|
| `nueva` | booleano (`true` / `false`) | Sí | `true` crea una conversación nueva; `false` continúa la última creada desde el mismo correo remitente |
| `texto` | texto | Sí | Pregunta del usuario |

`BOT_RESOLVER` recibe solo `conversacion` (entero, obligatorio): el id de la conversación.

### Ejemplos

```text
PREGUNTAR_BOT[nueva=true, texto="No puedo entrar a Moodle"]
PREGUNTAR_BOT[nueva=false, texto="Ya probé cambiar la contraseña y sigue igual"]
BOT_RESOLVER[conversacion=15]
```

## Validaciones de los campos

Solo lo básico: que el campo venga (no nulo) y que sea del tipo correcto. Las reglas genéricas de tipos están en `docs/Comandos globales.md`.

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `nueva` | booleano (`true` / `false`, sin comillas) | Sí | El campo 'nueva' es obligatorio. | El campo 'nueva' debe ser true o false. |
| `texto` | texto (entre comillas) | Sí | El campo 'texto' es obligatorio. | El campo 'texto' debe ser un texto entre comillas. |

Un `texto` vacío (`""`) cuenta como ausente.

**`BOT_RESOLVER`**

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `conversacion` | número entero | Sí | El campo 'conversacion' es obligatorio. | El campo 'conversacion' debe ser un número entero. |

## Estados de la conversación

| Estado | Cuándo se asigna |
|---|---|
| `abierta` | Al crear la conversación (`PREGUNTAR_BOT[nueva=true, ...]`) |
| `resuelta` | Cuando el usuario ejecuta `BOT_RESOLVER` |
| `escalada` | Automáticamente al crearse el ticket de la conversación (CU4) |

Reglas de transición: solo una conversación `abierta` puede pasar a `resuelta` o a `escalada`. `resuelta` y `escalada` son finales. `faq_id` dice **qué** FAQ respondió y `estado` dice **si funcionó**.

## Flujo

1. El usuario o visitante envía el correo con `PREGUNTAR_BOT[...]`.
2. El sistema identifica el comando como público: no exige que el remitente esté registrado.
3. Valida los campos (*Validaciones de los campos*) y luego las reglas de negocio (límite por hora y conversación previa, ver *Respuestas de error*).
4. Si `nueva=true`, crea una conversación con el correo del remitente en `correo_remitente`. Si `nueva=false`, usa la última conversación creada con ese correo.
5. Arma la respuesta con las **FAQ activas** y los últimos 3 mensajes de la conversación (si es continuación).
6. Guarda, en una sola transacción: el mensaje de quien pregunta (`emisor` = `docente` o `estudiante` si el remitente está registrado y activo; `visitante` si no) y el mensaje del bot (`emisor` = `bot`).
7. Si la respuesta salió de una FAQ, actualiza `conversacion.faq_id`.
8. Responde por correo con la estructura de *Respuesta exitosa*.

## Respuesta exitosa

| Parte | Contenido |
|---|---|
| **Título** | Bot de Ayuda |
| **Tabla** | Columnas `Conversación` (id), `Pregunta` (texto enviado) y `Respuesta` (texto del bot) |
| **Pista** (texto fijo debajo de la tabla) | Cómo continuar y cómo escalar a un ticket |

Pista (con el id real de la conversación):

```text
Para continuar: PREGUNTAR_BOT[nueva=false, texto="..."]
Si resolvió tu problema: BOT_RESOLVER[conversacion=15]
Si no resolvió tu problema, crea un ticket: CREAR_TICKET[conversacion=15, asunto="...", descripcion="..."]
Para crear un ticket debes estar registrado como docente o estudiante. Si no tienes cuenta: REGISTRAR_SOLICITANTE[...]
```

## Respuestas de error

Estructura: título **Error**, el mensaje y la línea `Uso:` con la sintaxis del comando.

| Comando | Línea `Uso:` |
|---|---|
| `PREGUNTAR_BOT` | `PREGUNTAR_BOT[nueva: booleano, texto: texto]` |
| `BOT_RESOLVER` | `BOT_RESOLVER[conversacion: entero]` |

Además de los mensajes de validación de campos, hay errores de negocio:

| Comando | Situación | Mensaje |
|---|---|---|
| `PREGUNTAR_BOT` | El remitente superó 20 consultas en la última hora (contadas por `correo_remitente`) | Alcanzaste el límite de 20 consultas por hora. Intenta más tarde o abre un ticket. |
| `PREGUNTAR_BOT` | `nueva=false` y no existe una conversación previa de ese remitente | No hay una conversación previa. Usa PREGUNTAR_BOT[nueva=true, texto="..."]. |
| `PREGUNTAR_BOT` | `nueva=false` y la última conversación está `escalada` | Tu última conversación ya fue escalada al ticket <ticket>. Usa RESPONDER_TICKET[ticket=<ticket>, texto="..."]. |
| `PREGUNTAR_BOT` | `nueva=false` y la última conversación está `resuelta` | Tu última conversación ya está resuelta. Usa PREGUNTAR_BOT[nueva=true, texto="..."]. |
| `BOT_RESOLVER` | La conversación no existe o no pertenece a ese remitente | No se encontró la conversación <id>. |
| `BOT_RESOLVER` | La conversación está `escalada` | La conversación ya fue escalada a un ticket y no puede marcarse como resuelta. |
| `BOT_RESOLVER` | La conversación ya está `resuelta` | La conversación ya está marcada como resuelta. |

## Respuesta exitosa de BOT_RESOLVER

| Parte | Contenido |
|---|---|
| **Título** | Conversación Resuelta |
| **Tabla** | Columnas `Conversación` (id) y `Estado` (`resuelta`) |
| **Texto fijo** | Gracias por confirmar. Si necesitas algo más, usa PREGUNTAR_BOT[nueva=true, texto="..."]. |

## Mensajes fijos del bot

Se devuelven en la columna `Respuesta` de la tabla y se guardan como mensaje del bot.

| Situación | Mensaje |
|---|---|
| Pregunta fuera de la mesa de ayuda | Solo puedo ayudarte con consultas de la mesa de ayuda. Si necesitas otra cosa, abre un ticket. |
| El modelo de lenguaje falla | No pude procesar tu consulta en este momento. Puedes abrir un ticket para que un técnico te ayude. |
| La consulta no está en las FAQ | Mensaje del bot indicando que no tiene esa información y recomendando abrir un ticket |

## Escalar a un ticket

El bot no crea el ticket: solo le indica al usuario cómo hacerlo con `CREAR_TICKET` (se detalla en el CU4). Para que se cree, el comando necesita:

| Requisito | Por qué |
|---|---|
| `conversacion` con el id de la conversación | Todo ticket nace de una conversación (`ticket.conversacion_id`) |
| Remitente registrado y activo con rol `DOCENTE` o `ESTUDIANTE` | Es el solicitante del ticket (`ticket.solicitante_id`) |
| La conversación está `abierta` y no tiene ya un ticket | Una conversación escala como máximo a un ticket, y una `resuelta` no se escala |

Al crearse el ticket, la conversación pasa a `escalada`. Desde ese momento, los mensajes de la conversación vienen de `docente` o `estudiante` (el solicitante) y de `tecnico`.

## Reglas de negocio

- El bot responde **solo** con la información de las FAQ activas; no inventa pasos.
- La respuesta del bot es corta (máximo 400 caracteres) y sin formato.
- La conversación se identifica por el correo remitente: dos remitentes distintos nunca comparten conversación, y nadie puede continuar la de otro.
- La respuesta incluye siempre el id de la conversación, porque `CREAR_TICKET` lo necesita para escalar.
- Si falla el modelo de lenguaje, la pregunta y el mensaje de respaldo igual se guardan.

## Decisiones tomadas

- **Qué FAQ usó el bot (`faq_id`):** se le pide al modelo que responda con la respuesta y el id de la FAQ usada (o ninguno). El id se valida contra las FAQ activas y se guarda en `conversacion.faq_id`. Solo se actualiza cuando el bot usa una FAQ; nunca se borra.
- **Visitante y límite por hora:** se cuenta por `correo_remitente`.
- **Resolución por el bot:** `conversacion.estado` reemplaza a `fecha_fin`. Solo el comando `BOT_RESOLVER` marca una conversación como `resuelta`, y solo si el correo remitente es el mismo que la creó.
- **Conversación resuelta:** no se puede continuar con `nueva=false`; el usuario abre otra con `nueva=true`.
- **Conversación escalada:** tampoco se continúa con el bot. Desde el escalado, el solicitante y el técnico hablan con `RESPONDER_TICKET` (CU4); el bot ya no interviene.

## Pendiente de definir

- Texto exacto de la respuesta cuando la consulta no está en las FAQ (hoy lo redacta el modelo).
- Diseño visual del correo HTML de respuesta (el contenido ya está definido arriba).
