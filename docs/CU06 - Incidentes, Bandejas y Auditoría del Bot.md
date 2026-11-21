# CU6. Incidentes, Bandejas y Auditoría del Bot

Consulta de **incidentes** (tickets) por medio de **bandejas** según el rol, y **auditoría** de lo que respondió el bot. Todos los comandos son de solo lectura: no cambian ningún dato. Crear, asignar y resolver tickets es del CU4.

## Acceso

| Nivel | Quién | Comandos |
|---|---|---|
| **Director** | `DIRECTOR` | `LISTAR_TICKET`, `MOSTRAR_TICKET` (todos los tickets), `LISTAR_CONVERSACION`, `MOSTRAR_CONVERSACION` |
| **Técnico** | `TECNICO` | `LISTAR_TICKET`, `MOSTRAR_TICKET` (solo los que tiene asignados) |
| **Solicitante** | `DOCENTE` o `ESTUDIANTE` | `LISTAR_TICKET`, `MOSTRAR_TICKET` (solo los suyos) |

## Entidades involucradas

`ticket`, `asignacion`, `categoria`, `usuario`, `conversacion`, `mensaje` y `faq` (ver `docs/Diseño conceptual.md`).

## Bandejas

Una bandeja es el resultado de `LISTAR_TICKET` filtrado por quién lo pide: el sistema solo muestra lo que cada rol puede ver.

| Bandeja | Quién | Comando |
|---|---|---|
| Todos los tickets | Director | `LISTAR_TICKET[*]` |
| Sin asignar | Director | `LISTAR_TICKET["nuevo"]` |
| Tickets asignados a mí | Técnico | `LISTAR_TICKET[*]` (solo ve los que tienen una `asignacion` `activa` suya) |
| Mis tickets | Solicitante | `LISTAR_TICKET[*]` (solo ve los que creó) |

## Comandos

Sintaxis: `COMANDO[valor1, valor2]`, solo posicional: el orden lo define la declaración del comando. Un valor vacío (`[, , 4]`) significa "no enviado" y solo se permite en campos opcionales. Nombres en español: `VERBO_ENTIDAD`. `[*]` significa "todos".

### Incidentes

| Comando | Quién | Descripción |
|---|---|---|
| `LISTAR_TICKET[*]` | Director, Técnico, Solicitante | Lista los tickets visibles para el remitente. Filtros opcionales, en este orden: `estado`, `categoria_id`, `tecnico_id` |
| `MOSTRAR_TICKET[ticket_id]` | Director, técnico asignado, solicitante | Detalle del ticket, sus asignaciones y su hilo de mensajes |

### Auditoría del bot

| Comando | Quién | Descripción |
|---|---|---|
| `LISTAR_CONVERSACION[*]` | Director | Lista las conversaciones con el bot. Filtros opcionales, en este orden: `estado`, `faq_id` |
| `MOSTRAR_CONVERSACION[conversacion_id]` | Director | Muestra una conversación con todos sus mensajes y la FAQ usada |

### Ejemplos

```text
LISTAR_TICKET[*]
LISTAR_TICKET["nuevo"]
LISTAR_TICKET["pendiente", 1]
LISTAR_TICKET[, , 4]
MOSTRAR_TICKET[7]
LISTAR_CONVERSACION[*]
LISTAR_CONVERSACION["resuelta"]
LISTAR_CONVERSACION[, 2]
MOSTRAR_CONVERSACION[15]
```

## Validaciones de los campos

Solo lo básico: que el campo venga (no nulo) y que sea del tipo correcto. Reglas genéricas en `docs/Comandos globales.md`. `—` significa que el campo es opcional.

| Comando | Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|---|
| `LISTAR_TICKET` | `estado` | texto | No | — | El campo 'estado' debe ser un texto entre comillas. |
| `LISTAR_TICKET` | `categoria_id` | número entero | No | — | El campo 'categoria_id' debe ser un número entero. |
| `LISTAR_TICKET` | `tecnico_id` | número entero | No | — | El campo 'tecnico_id' debe ser un número entero. |
| `MOSTRAR_TICKET` | `ticket_id` | número entero | Sí | El campo 'ticket_id' es obligatorio. | El campo 'ticket_id' debe ser un número entero. |
| `LISTAR_CONVERSACION` | `estado` | texto | No | — | El campo 'estado' debe ser un texto entre comillas. |
| `LISTAR_CONVERSACION` | `faq_id` | número entero | No | — | El campo 'faq_id' debe ser un número entero. |
| `MOSTRAR_CONVERSACION` | `conversacion_id` | número entero | Sí | El campo 'conversacion_id' es obligatorio. | El campo 'conversacion_id' debe ser un número entero. |

Los comandos `LISTAR_*` usan `[*]` para listar todo, o los filtros opcionales en lugar del `*`.

## Respuestas exitosas

| Comando | Título | Tabla |
|---|---|---|
| `LISTAR_TICKET` | Tickets | `Id`, `Asunto`, `Estado`, `Categoría`, `Solicitante`, `Técnico` (el de la asignación `activa`), `Fecha` (`fecha_creacion`) |
| `MOSTRAR_TICKET` | Ticket <id> | Tarjeta con los datos del ticket (`Asunto`, `Descripción`, `Estado`, `Categoría`, `Solicitante`, `Fecha`, `Fecha resuelto`) y una línea `Asignación <n>` por cada asignación (`Técnico - estado - fecha`); tabla de **Mensajes** (`Fecha`, `Emisor`, `Mensaje`) |
| `LISTAR_CONVERSACION` | Conversaciones | `Id`, `Correo remitente`, `Estado`, `FAQ usada` (pregunta), `Ticket` (id o vacío), `Fecha` |
| `MOSTRAR_CONVERSACION` | Conversación <id> | Tarjeta con los datos (`Correo remitente`, `Estado`, `FAQ usada`, `Ticket`, `Fecha`); tabla de **Mensajes** (`Fecha`, `Emisor`, `Mensaje`) |

Las líneas `Asignación <n>` de `MOSTRAR_TICKET` dejan ver si el ticket fue reasignado: hay más de una, y las anteriores están `reasignada`. Las fechas se muestran con formato `yyyy-MM-ddTHH:mm:ss`.

## Respuestas de error

Estructura: título **Error** y el mensaje. La sintaxis de cada comando se consulta con `AYUDA[*]`.

| Comando | Situación | Mensaje |
|---|---|---|
| `LISTAR_TICKET` | `estado` no es un estado de ticket | El estado '<estado>' no es válido. Estados válidos: nuevo, asignado, en_proceso, pendiente, resuelto, cerrado. |
| `LISTAR_TICKET` | La `categoria_id` no existe | No se encontró la categoría con id <id>. |
| `LISTAR_TICKET` | Un remitente que no es Director usa el filtro `tecnico_id` | Solo el Director puede filtrar por técnico. |
| `LISTAR_TICKET` | El `tecnico_id` no existe o no es `TECNICO` | El usuario <id> no es un técnico. |
| `LISTAR_TICKET` / `MOSTRAR_TICKET` | El remitente no es Director, técnico ni solicitante | No tienes permiso para ejecutar este comando. |
| `MOSTRAR_TICKET` | No existe un ticket con ese `id` | No se encontró el ticket con id <id>. |
| `MOSTRAR_TICKET` | El remitente no es el Director, el técnico asignado ni el solicitante | No tienes permiso sobre este ticket. |
| `LISTAR_CONVERSACION` | `estado` no es un estado de conversación | El estado '<estado>' no es válido. Estados válidos: abierta, resuelta, escalada. |
| `LISTAR_CONVERSACION` | La `faq_id` no existe | No se encontró la FAQ con id <id>. |
| `LISTAR_CONVERSACION` / `MOSTRAR_CONVERSACION` | El remitente no tiene el rol `DIRECTOR` | No tienes permiso para ejecutar este comando. |
| `MOSTRAR_CONVERSACION` | No existe una conversación con ese `id` | No se encontró la conversación <id>. |

## Reglas de negocio

- Todos los comandos son de **solo lectura**.
- Cada rol ve únicamente lo suyo: el solicitante, sus tickets; el técnico, los que tiene asignados (asignación `activa`); el Director, todo.
- Un ticket reasignado deja de aparecer en la bandeja del técnico anterior.
- La auditoría del bot es solo del Director. Muestra qué preguntó el usuario, qué respondió el bot (mensajes con `emisor = bot`), qué FAQ usó (`conversacion.faq_id`) y si la conversación terminó `resuelta` o `escalada`.
- Las respuestas muestran el correo remitente de las conversaciones solo al Director.
- Los filtros se combinan con "y": `LISTAR_TICKET["pendiente", 1]` devuelve los tickets que cumplen ambos.

## Decisiones tomadas

- **Bandejas:** no hay un comando por bandeja; es el mismo `LISTAR_TICKET` filtrado por el rol de quien lo ejecuta.
- **Visibilidad del técnico:** solo ve los tickets que tiene asignados; no ve los `nuevo`, que asigna el Director.
- **Auditoría:** solo el Director revisa las conversaciones del bot.
- **Alcance:** este caso de uso solo consulta. Las fechas y los reportes agregados (FRT, MTTR, estadísticas) son de los CU7 y CU8.

## Pendiente de definir

- Formato exacto de las tablas del correo y diseño del correo HTML.
- Paginación: cuántas filas devuelve un listado largo (el correo tiene límite práctico de tamaño).
- Si el Director puede marcar o comentar una conversación auditada (por ejemplo, "respuesta incorrecta del bot").
