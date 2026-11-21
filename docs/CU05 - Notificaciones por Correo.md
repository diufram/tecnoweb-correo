# CU5. Notificaciones por Correo

El sistema avisa por correo a las personas involucradas en un ticket cada vez que este cambia. Las notificaciones son **solo informativas**: no se puede responder a ellas. Para actuar sobre un ticket el usuario siempre envía un comando (`RESPONDER_TICKET`, `CERRAR_TICKET`, etc., ver CU4). Por eso este caso de uso no tiene que enlazar respuestas con tickets: lo único que se sincroniza es el hilo visual de los correos de un mismo ticket.

## Acceso

| Nivel | Quién | Qué |
|---|---|---|
| **Automático** | El sistema | Envía las notificaciones cuando un comando del CU4 cambia un ticket |
| **Director** | `DIRECTOR` activo | `LISTAR_NOTIFICACION[...]` para consultar las notificaciones enviadas |

## Entidades involucradas

`notificacion`, `ticket`, `asignacion`, `usuario` (ver `docs/Diseño conceptual.md`).

| Entidad | Uso en este caso de uso |
|---|---|
| **notificacion** | Un registro por cada correo enviado: ticket_id, asunto, cuerpo, destinatario_correo |
| **ticket** | Origen de la notificación; de él salen el solicitante, el técnico y los datos del aviso |

## Notificaciones automáticas

Se envía un correo por cada cambio del ticket. La clasificación (`CLASIFICAR_TICKET`) no cambia el estado y no notifica.

| Evento (comando) | Estado resultante | Destinatario | Contenido |
|---|---|---|---|
| `CREAR_TICKET` | `nuevo` | Solicitante | Confirma que su ticket fue creado (id y asunto) |
| `ASIGNAR_TICKET` (asignar o reasignar) | `asignado` | Solicitante y técnico asignado (dos correos) | Solicitante: quién atenderá su ticket. Técnico: se le asignó el ticket |
| `RESPONDER_TICKET` del técnico | `pendiente` | Solicitante | Texto de la respuesta del técnico |
| `RESPONDER_TICKET` del solicitante | `en_proceso` | Técnico asignado | Texto de la respuesta del solicitante |
| `RESOLVER_TICKET` | `resuelto` | Solicitante | Su ticket fue resuelto y cómo cerrarlo: `CERRAR_TICKET[7]` |
| `CERRAR_TICKET` | `cerrado` | Técnico asignado | El solicitante cerró el ticket |

## Formato del correo

| Parte | Contenido |
|---|---|
| **Asunto** | `[Ticket #<id>] <asunto del ticket>`. Todos los correos de un ticket llevan el mismo asunto, así el cliente de correo los agrupa en un solo hilo |
| **Cuerpo** | Qué ocurrió (según la tabla anterior), los datos del ticket (id, asunto, estado) y, en las respuestas, el texto del mensaje |
| **Pie fijo** | `Este correo es solo informativo, no respondas a él. Para responder el ticket usa: RESPONDER_TICKET[<id>, "..."]` |

Cada correo enviado se guarda como `notificacion` con el `asunto`, el `cuerpo` y el `destinatario_correo`; su fecha de envío es la `fecha_creacion`.

## Si el usuario responde a una notificación

Las respuestas a una notificación no se asocian a ningún ticket. El sistema las trata como cualquier correo sin comando válido (comportamiento global del sistema, ver `docs/Comandos globales.md`) y no cambia ningún ticket. El pie del correo ya indica qué comando usar.

El comando se lee solo del **asunto** del correo: el cuerpo y el texto citado de mensajes anteriores no se interpretan. Así, el ejemplo `RESPONDER_TICKET[...]` del pie de una notificación, que un cliente de correo cita al responder, no se ejecuta por accidente.

## Comando

Sintaxis: `COMANDO[valor1, valor2]`, solo posicional: el orden lo define la declaración del comando. Un valor vacío (`[, , 4]`) significa "no enviado" y solo se permite en campos opcionales. Nombres en español: `VERBO_ENTIDAD`. `[*]` significa "todos".

| Comando | Quién | Descripción |
|---|---|---|
| `LISTAR_NOTIFICACION[*]` | Director | Lista todas las notificaciones enviadas. Filtro opcional: `ticket_id` |

### Validaciones de los campos

Solo lo básico: que el campo venga (no nulo) y que sea del tipo correcto. Reglas genéricas en `docs/Comandos globales.md`.

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `ticket_id` | número entero | No (se usa `[*]` o este filtro) | — | El campo 'ticket_id' debe ser un número entero. |

### Ejemplos

```text
LISTAR_NOTIFICACION[*]
LISTAR_NOTIFICACION[7]
```

### Respuesta exitosa

| Parte | Contenido |
|---|---|
| **Título** | Notificaciones |
| **Tabla** | Columnas `Id`, `Ticket`, `Destinatario`, `Asunto` y `Fecha` (`fecha_creacion`, `yyyy-MM-ddTHH:mm:ss`) |

### Respuestas de error

Estructura: título **Error** y el mensaje. La sintaxis de cada comando se consulta con `AYUDA[*]`.

| Situación | Mensaje |
|---|---|
| El remitente no es un Director activo | No tienes permiso para ejecutar este comando. |
| No existe un ticket con ese `id` | No se encontró el ticket con id <id>. |

## Reglas de negocio

- Las notificaciones las genera el sistema; ningún usuario puede crearlas, modificarlas ni borrarlas.
- Todas las notificaciones de un ticket usan el mismo asunto `[Ticket #<id>] <asunto del ticket>`.
- Solo se notifica a personas involucradas en el ticket: el solicitante y el técnico asignado.
- Las notificaciones no admiten respuesta y no cambian el estado de ningún ticket.
- Si falla el envío del correo, el comando del CU4 igual se completa; la falla se registra en el log.

## Decisiones tomadas

- **Solo informativas:** las notificaciones no se responden. Por eso no se enlazan respuestas por etiqueta ni por encabezados `Message-ID` / `In-Reply-To`, y `notificacion` no necesita campos extra.
- **Eventos:** se notifica cada cambio del ticket (crear, asignar o reasignar, respuesta, resolver y cerrar), siempre a la contraparte; el solicitante es quien más correos recibe.
- **Hilo:** se sincroniza con el asunto común `[Ticket #<id>] ...`.

## Pendiente de definir

- Diseño visual del correo HTML y formato exacto de la respuesta de `LISTAR_NOTIFICACION`.
- Reintentos o registro del estado cuando falla el envío (hoy `notificacion` no guarda el estado del envío).
- Adjuntos: si los correos entrantes de `CREAR_TICKET` y `RESPONDER_TICKET` pueden traer archivos y se guardan como `adjunto`.
- Para qué se usa ahora `mensaje.correo_id_mensaje`: ya no enlaza respuestas. Propuesta: detectar correos duplicados (el mismo correo procesado dos veces); si no se usa, se elimina del modelo.
