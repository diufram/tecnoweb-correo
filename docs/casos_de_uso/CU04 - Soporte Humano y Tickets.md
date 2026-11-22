# CU4. Soporte Humano y Tickets

Cuando el bot no resuelve el problema, el usuario abre un **ticket** y un técnico lo atiende. Este caso de uso cubre el ciclo completo: crear, asignar, responder, clasificar, resolver y cerrar. Los datos de Moodle no se consolidan ni se guardan por ahora (esa integración queda para después). El listado y las bandejas de tickets son del CU6; los correos de aviso son del CU5.

## Acceso

| Nivel | Quién | Comandos |
|---|---|---|
| **Solicitante** | `DOCENTE` o `ESTUDIANTE` registrado | `CREAR_TICKET`, `CERRAR_TICKET`, `RESPONDER_TICKET` (en sus tickets) |
| **Técnico** | `TECNICO` asignado al ticket | `RESPONDER_TICKET`, `CLASIFICAR_TICKET`, `RESOLVER_TICKET` |
| **Director** | `DIRECTOR` | `ASIGNAR_TICKET` |

## Entidades involucradas

`ticket`, `asignacion`, `conversacion`, `mensaje`, `categoria` y `usuario` (ver `docs/Diseño conceptual.md`).

| Entidad | Uso en este caso de uso |
|---|---|
| **ticket** | conversacion_id, solicitante_id, categoria_id (opcional), asunto, descripcion, estado, fecha_resuelto |
| **asignacion** | Técnico que atiende el ticket. Una `activa` por ticket; las anteriores quedan `reasignada` |
| **conversacion** | La que originó el ticket. Pasa a `escalada` al crearlo |
| **mensaje** | Las respuestas entre técnico y solicitante son mensajes de esa conversación |

## Estados del ticket

| Estado | Significado | Cómo se llega |
|---|---|---|
| `nuevo` | Creado, sin técnico | `CREAR_TICKET` |
| `asignado` | Tiene técnico, aún sin respuesta | `ASIGNAR_TICKET` sobre un ticket `nuevo` |
| `pendiente` | El técnico respondió y espera al solicitante | `RESPONDER_TICKET` del técnico |
| `en_proceso` | El solicitante respondió; el técnico debe atender | `RESPONDER_TICKET` del solicitante |
| `resuelto` | El técnico lo resolvió (se llena `fecha_resuelto`) | `RESOLVER_TICKET` |
| `cerrado` | El solicitante confirmó la solución | `CERRAR_TICKET` |

`resuelto` solo puede pasar a `cerrado`. `cerrado` es final. FRT y MTTR se calculan en el CU7 con estas fechas y el primer mensaje con `emisor = tecnico`.

## Comandos

Sintaxis: `COMANDO[valor1, valor2]`, solo posicional: el orden lo define la declaración del comando. Nombres en español: `VERBO_ENTIDAD`.

| Comando | Quién | Descripción |
|---|---|---|
| `CREAR_TICKET[conversacion_id, asunto, descripcion]` | Solicitante | Escala una conversación `abierta` a un ticket `nuevo` |
| `ASIGNAR_TICKET[ticket_id, tecnico_id]` | Director | Asigna o reasigna el ticket a un técnico |
| `RESPONDER_TICKET[ticket_id, texto]` | Técnico asignado o solicitante | Agrega un mensaje al ticket |
| `CLASIFICAR_TICKET[ticket_id, categoria_id]` | Técnico asignado | Asigna la categoría del ticket |
| `RESOLVER_TICKET[ticket_id]` | Técnico asignado | Marca el ticket como `resuelto` |
| `CERRAR_TICKET[ticket_id]` | Solicitante | Cierra un ticket `resuelto` |

### Ejemplos

```text
CREAR_TICKET[15, "No puedo entrar a Moodle", "Ya probé cambiar la contraseña y sigue igual"]
ASIGNAR_TICKET[7, 4]
RESPONDER_TICKET[7, "Probamos con tu usuario, ¿puedes intentar de nuevo?"]
CLASIFICAR_TICKET[7, 1]
RESOLVER_TICKET[7]
CERRAR_TICKET[7]
```

## Validaciones de los campos

Solo lo básico: que el campo venga (no nulo) y que sea del tipo correcto. Reglas genéricas en `docs/Comandos globales.md`. Los campos se leen por posición, en el orden de la sintaxis. Un valor vacío cuenta como ausente.

Mensajes de campo que se repiten (se reemplaza el nombre del campo):

| Campo | Tipo | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|
| `conversacion_id` | número entero | El campo 'conversacion_id' es obligatorio. | El campo 'conversacion_id' debe ser un número entero. |
| `ticket_id` | número entero | El campo 'ticket_id' es obligatorio. | El campo 'ticket_id' debe ser un número entero. |
| `tecnico_id` | número entero | El campo 'tecnico_id' es obligatorio. | El campo 'tecnico_id' debe ser un número entero. |
| `categoria_id` | número entero | El campo 'categoria_id' es obligatorio. | El campo 'categoria_id' debe ser un número entero. |
| `asunto` | texto | El campo 'asunto' es obligatorio. | El campo 'asunto' debe ser un texto entre comillas. |
| `descripcion` | texto | El campo 'descripcion' es obligatorio. | El campo 'descripcion' debe ser un texto entre comillas. |
| `texto` | texto | El campo 'texto' es obligatorio. | El campo 'texto' debe ser un texto entre comillas. |

Campos obligatorios por comando (todos los de la sintaxis): `CREAR_TICKET` (`conversacion_id`, `asunto`, `descripcion`), `ASIGNAR_TICKET` (`ticket`, `tecnico`), `RESPONDER_TICKET` (`ticket`, `texto`), `CLASIFICAR_TICKET` (`ticket`, `categoria`), `RESOLVER_TICKET` y `CERRAR_TICKET` (`ticket`).

## Respuestas exitosas

| Comando | Título | Tabla |
|---|---|---|
| `CREAR_TICKET` | Ticket Creado | Tabla del ticket (abajo) |
| `ASIGNAR_TICKET` | Ticket Asignado | `Ticket`, `Técnico`, `Estado`, `Reasignado` (`sí` / `no`) |
| `RESPONDER_TICKET` | Respuesta Enviada | Tabla del ticket |
| `CLASIFICAR_TICKET` | Ticket Clasificado | Tabla del ticket |
| `RESOLVER_TICKET` | Ticket Resuelto | Tabla del ticket |
| `CERRAR_TICKET` | Ticket Cerrado | Tabla del ticket |

Tabla del ticket: `Ticket` (id), `Asunto`, `Estado`, `Conversación` (id), `Categoría` (vacía si no tiene) y `Fecha resuelto` (`yyyy-MM-ddTHH:mm:ss`, vacía si no está resuelto).

## Respuestas de error

Estructura: título **Error** y el mensaje. La sintaxis de cada comando se consulta con `AYUDA[*]`.

| Comando | Situación | Mensaje |
|---|---|---|
| `CREAR_TICKET` | El remitente no es un `DOCENTE` o `ESTUDIANTE` registrado | Solo los docentes y estudiantes registrados pueden crear tickets. Si no tienes cuenta usa REGISTRAR_SOLICITANTE[...]. |
| `CREAR_TICKET` | La conversación no existe o no es de ese remitente | No se encontró la conversación <id>. |
| `CREAR_TICKET` | La conversación ya está `escalada` | La conversación ya tiene un ticket. |
| `CREAR_TICKET` | La conversación está `resuelta` | La conversación ya fue marcada como resuelta y no puede escalarse. |
| `ASIGNAR_TICKET` | El remitente no tiene el rol `DIRECTOR` | No tienes permiso para ejecutar este comando. |
| `ASIGNAR_TICKET` | El `tecnico_id` no existe o no es `TECNICO` | El usuario <id> no es un técnico. |
| `ASIGNAR_TICKET` | El ticket ya está asignado a ese técnico | El ticket ya está asignado a ese técnico. |
| `ASIGNAR_TICKET` | El ticket está `resuelto` o `cerrado` | El ticket está <estado> y no admite cambios. |
| `RESPONDER_TICKET` | El remitente no es el técnico asignado ni el solicitante | No tienes permiso sobre este ticket. |
| `RESPONDER_TICKET` | El ticket está `resuelto` o `cerrado` | El ticket está <estado> y no admite respuestas. |
| `RESPONDER_TICKET` | El técnico responde un ticket `nuevo` (sin asignar) | El ticket aún no tiene técnico asignado. |
| `CLASIFICAR_TICKET` | El remitente no es el técnico asignado | No tienes permiso sobre este ticket. |
| `CLASIFICAR_TICKET` | La categoría no existe | No se encontró la categoría con id <id>. |
| `CLASIFICAR_TICKET` | La categoría está inactiva | La categoría '<nombre>' está inactiva. |
| `CLASIFICAR_TICKET` | El ticket está `cerrado` | El ticket está cerrado y no admite cambios. |
| `RESOLVER_TICKET` | El remitente no es el técnico asignado | No tienes permiso sobre este ticket. |
| `RESOLVER_TICKET` | El ticket no está `asignado`, `en_proceso` ni `pendiente` | Solo se puede resolver un ticket asignado, en proceso o pendiente. |
| `CERRAR_TICKET` | El remitente no es el solicitante | No tienes permiso sobre este ticket. |
| `CERRAR_TICKET` | El ticket no está `resuelto` | Solo se puede cerrar un ticket resuelto. |
| Todos los que reciben `ticket_id` | No existe un ticket con ese `id` | No se encontró el ticket con id <id>. |

## Reglas de negocio

- Todo ticket nace de una conversación `abierta` (`ticket.conversacion_id`), y esa conversación pasa a `escalada` al crearse. Una conversación tiene como máximo un ticket.
- El **solicitante** es el remitente de `CREAR_TICKET` (`ticket.solicitante_id`).
- Un ticket tiene una sola asignación `activa`. Al reasignar, la anterior pasa a `reasignada` y se crea la nueva, en la misma transacción.
- Reasignar un ticket `nuevo` o sin técnico lo deja `asignado`; reasignar uno en otro estado no cambia su estado.
- Solo el técnico con la asignación `activa` puede responder, clasificar y resolver; el solicitante, responder y cerrar.
- `RESPONDER_TICKET` es el mismo comando para el técnico y para el solicitante; el sistema distingue quién escribe por el remitente. Una vez escalada la conversación, el bot ya no responde en ella (`PREGUNTAR_BOT` con `nueva` en `false` devuelve un error que indica usar `RESPONDER_TICKET`).
- Las respuestas se guardan como `mensaje` de la conversación del ticket, con `emisor` = rol de quien escribe (`tecnico`, `docente` o `estudiante`).
- `fecha_resuelto` se llena al resolver; con el primer mensaje del técnico permite calcular FRT y MTTR (CU7).
- Un ticket `resuelto` o `cerrado` no admite respuestas ni cambios de técnico; no se puede reabrir.
- Cada evento (crear, asignar, resolver, cerrar) genera una notificación por correo (CU5).

## Decisiones tomadas

- **Asignación:** solo el Director asigna y reasigna (`ASIGNAR_TICKET`). Los técnicos no se auto-asignan.
- **Resolución:** el técnico resuelve (`RESOLVER_TICKET`) y el solicitante cierra (`CERRAR_TICKET`).
- **Categoría del ticket:** la asigna el técnico con `CLASIFICAR_TICKET`; por eso `ticket.categoria_id` es opcional.
- **Estados por respuesta:** responde el técnico, el ticket queda `pendiente`; responde el solicitante, queda `en_proceso`.
- **Moodle:** no se consolidan ni se guardan datos de Moodle por ahora.

## Pendiente de definir

- Formato exacto de la respuesta de cada comando (columnas del correo), junto con el diseño del correo.
- Si el solicitante puede reabrir un ticket `resuelto` que no quedó resuelto (hoy no puede).
- Si un ticket `resuelto` se cierra solo después de cierto tiempo cuando el solicitante no lo confirma.
- Si el Director puede ver o intervenir (responder) en cualquier ticket.
