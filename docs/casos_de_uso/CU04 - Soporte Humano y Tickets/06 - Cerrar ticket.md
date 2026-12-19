# 06 · Cerrar ticket

| Campo | Valor |
|---|---|
| Caso de uso | CU04 · Soporte Humano y Tickets |
| Comando | `CERRAR_TICKET[ticket_id]` |
| Acceso | Solicitante del ticket |
| Actores | Docente, Estudiante |

> Diagrama de secuencia: [CERRAR_TICKET](<../../diagramas_secuencia/CU04 - Soporte Humano y Tickets/CERRAR_TICKET.md>)

## Precondiciones

- El remitente es el solicitante del ticket.
- El ticket está `resuelto`.

## Pasos

1. El solicitante envía el comando con el ticket.
2. El sistema valida el campo.
3. Busca el ticket y comprueba que el remitente sea el solicitante y que esté `resuelto`.
4. Pasa el ticket a `cerrado`.
5. Notifica al técnico asignado (CU5).
6. Responde con el ticket.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `ticket_id` | Obligatorio, número entero mayor que 0 | El campo 'ticket_id' debe ser un número entero. |

## Respuesta

Título **Ticket Cerrado**. Tabla del ticket: `Ticket` (id), `Asunto`, `Estado`, `Conversación` (id), `Categoría` (vacía si no tiene) y `Fecha resuelto` (`yyyy-MM-ddTHH:mm:ss`, vacía si no está resuelto).

## Errores

| Caso | Mensaje |
|---|---|
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| No existe un ticket con ese `ticket_id` | No se encontró el ticket con id <ticket_id>. |
| El remitente no es el solicitante | No tienes permiso sobre este ticket. |
| El ticket no está `resuelto` | Solo se puede cerrar un ticket resuelto. |

## Criterios de aceptación

- [ ] El ticket `resuelto` queda `cerrado`.
- [ ] Solo el solicitante puede cerrarlo.
- [ ] Un ticket no resuelto se rechaza.
- [ ] El técnico recibe un correo.
