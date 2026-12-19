# 03 · Responder ticket

| Campo | Valor |
|---|---|
| Caso de uso | CU04 · Soporte Humano y Tickets |
| Comando | `RESPONDER_TICKET[ticket_id, texto]` |
| Acceso | Técnico asignado o solicitante del ticket |
| Actores | Técnico, Docente, Estudiante |

> Diagramas de secuencia: [RESPONDER_TICKET_TECNICO](<../../diagramas_secuencia/CU04 - Soporte Humano y Tickets/RESPONDER_TICKET_TECNICO.md>) · [RESPONDER_TICKET_SOLICITANTE](<../../diagramas_secuencia/CU04 - Soporte Humano y Tickets/RESPONDER_TICKET_SOLICITANTE.md>)

## Precondiciones

- El remitente es el técnico con la asignación `activa` o el solicitante del ticket.
- El ticket no está `resuelto` ni `cerrado`.

## Pasos

1. El remitente envía el comando con el ticket y el texto.
2. El sistema valida los campos.
3. Busca el ticket y determina si escribe el técnico o el solicitante.
4. Guarda el texto como `mensaje` de la conversación (`emisor` = `tecnico`, `docente` o `estudiante`).
5. Si responde el técnico, el ticket pasa a `pendiente`; si responde el solicitante, a `en_proceso`.
6. Notifica a la contraparte (CU5).
7. Responde con el ticket.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `ticket_id` | Obligatorio, número entero mayor que 0 | El campo 'ticket_id' debe ser un número entero. |
| `texto` | Obligatorio, texto de 5 a 500 caracteres | El campo 'texto' debe tener entre 5 y 500 caracteres. |

## Respuesta

Título **Respuesta Enviada**. Tabla del ticket: `Ticket` (id), `Asunto`, `Estado`, `Conversación` (id), `Categoría` (vacía si no tiene) y `Fecha resuelto` (`yyyy-MM-ddTHH:mm:ss`, vacía si no está resuelto).

## Errores

| Caso | Mensaje |
|---|---|
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| No existe un ticket con ese `ticket_id` | No se encontró el ticket con id <ticket_id>. |
| El remitente no es el técnico asignado ni el solicitante | No tienes permiso sobre este ticket. |
| El ticket está `resuelto` o `cerrado` | El ticket está <estado> y no admite respuestas. |
| El técnico responde un ticket `nuevo` (sin asignar) | El ticket aún no tiene técnico asignado. |

## Criterios de aceptación

- [ ] Responde el técnico: el ticket queda `pendiente`.
- [ ] Responde el solicitante: el ticket queda `en_proceso`.
- [ ] El mensaje queda en la conversación del ticket.
- [ ] Nadie ajeno al ticket puede responder.
- [ ] La contraparte recibe un correo con el texto.
