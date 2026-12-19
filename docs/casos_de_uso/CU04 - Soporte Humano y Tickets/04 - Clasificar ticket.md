# 04 · Clasificar ticket

| Campo | Valor |
|---|---|
| Caso de uso | CU04 · Soporte Humano y Tickets |
| Comando | `CLASIFICAR_TICKET[ticket_id, categoria_id]` |
| Acceso | Técnico asignado |
| Actores | Técnico |

> Diagrama de secuencia: [CLASIFICAR_TICKET](<../../diagramas_secuencia/CU04 - Soporte Humano y Tickets/CLASIFICAR_TICKET.md>)

## Precondiciones

- El remitente está registrado con rol `TECNICO` y tiene la asignación `activa` del ticket.

## Pasos

1. El técnico envía el comando con el ticket y la categoría.
2. El sistema valida los campos.
3. Busca el ticket y comprueba que el remitente sea el técnico asignado y que no esté `cerrado`.
4. Busca la categoría y comprueba que esté activa.
5. Asigna la categoría al ticket.
6. Responde con el ticket.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `ticket_id` | Obligatorio, número entero mayor que 0 | El campo 'ticket_id' debe ser un número entero. |
| `categoria_id` | Obligatorio, número entero mayor que 0 | El campo 'categoria_id' debe ser un número entero. |

## Respuesta

Título **Ticket Clasificado**. Tabla del ticket: `Ticket` (id), `Asunto`, `Estado`, `Conversación` (id), `Categoría` (vacía si no tiene) y `Fecha resuelto` (`yyyy-MM-ddTHH:mm:ss`, vacía si no está resuelto). No cambia el estado ni envía notificación.

## Errores

| Caso | Mensaje |
|---|---|
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| No existe un ticket con ese `ticket_id` | No se encontró el ticket con id <ticket_id>. |
| El remitente no es el técnico asignado | No tienes permiso sobre este ticket. |
| La categoría no existe | No se encontró la categoría con id <categoria_id>. |
| La categoría está inactiva | La categoría '<nombre>' está inactiva. |
| El ticket está `cerrado` | El ticket está cerrado y no admite cambios. |

## Criterios de aceptación

- [ ] El ticket queda con la categoría indicada.
- [ ] Una categoría inactiva se rechaza.
- [ ] Solo el técnico asignado puede clasificar.
- [ ] El estado del ticket no cambia.
