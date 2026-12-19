# 05 · Resolver ticket

| Campo | Valor |
|---|---|
| Caso de uso | CU04 · Soporte Humano y Tickets |
| Comando | `RESOLVER_TICKET[ticket_id]` |
| Acceso | Técnico asignado |
| Actores | Técnico |

> Diagrama de secuencia: [RESOLVER_TICKET](<../../diagramas_secuencia/CU04 - Soporte Humano y Tickets/RESOLVER_TICKET.md>)

## Precondiciones

- El remitente está registrado con rol `TECNICO` y tiene la asignación `activa` del ticket.
- El ticket está `asignado`, `en_proceso` o `pendiente`.

## Pasos

1. El técnico envía el comando con el ticket.
2. El sistema valida el campo.
3. Busca el ticket y comprueba que el remitente sea el técnico asignado y que el estado lo permita.
4. Pasa el ticket a `resuelto` y llena `fecha_resuelto`.
5. Notifica al solicitante, con la forma de cerrarlo (CU5).
6. Responde con el ticket.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `ticket_id` | Obligatorio, número entero mayor que 0 | El campo 'ticket_id' debe ser un número entero. |

## Respuesta

Título **Ticket Resuelto**. Tabla del ticket: `Ticket` (id), `Asunto`, `Estado`, `Conversación` (id), `Categoría` (vacía si no tiene) y `Fecha resuelto` (`yyyy-MM-ddTHH:mm:ss`, vacía si no está resuelto).

## Errores

| Caso | Mensaje |
|---|---|
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| No existe un ticket con ese `ticket_id` | No se encontró el ticket con id <ticket_id>. |
| El remitente no es el técnico asignado | No tienes permiso sobre este ticket. |
| El ticket no está `asignado`, `en_proceso` ni `pendiente` | Solo se puede resolver un ticket asignado, en proceso o pendiente. |

## Criterios de aceptación

- [ ] El ticket queda `resuelto` con `fecha_resuelto`.
- [ ] Solo el técnico asignado puede resolver.
- [ ] Un ticket `nuevo`, `resuelto` o `cerrado` se rechaza.
- [ ] El solicitante recibe un correo con `CERRAR_TICKET`.
