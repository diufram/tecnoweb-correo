# 02 · Ver ticket

| Campo | Valor |
|---|---|
| Caso de uso | CU06 · Incidentes, Bandejas y Auditoría del Bot |
| Comando | `MOSTRAR_TICKET[ticket_id]` |
| Acceso | Director, técnico asignado y solicitante del ticket |
| Actores | Director, Técnico, Docente, Estudiante |

> Diagrama de secuencia: [MOSTRAR_TICKET](<../../diagramas_secuencia/CU06 - Incidentes, Bandejas y Auditoría del Bot/MOSTRAR_TICKET.md>)

## Precondiciones

- El remitente es el Director, el técnico asignado o el solicitante del ticket.

## Pasos

1. El usuario envía el comando con el id del ticket.
2. El sistema verifica el rol del remitente.
3. Valida el campo.
4. Busca el ticket y comprueba que el remitente tenga acceso a él.
5. Consulta sus asignaciones y los mensajes de su conversación.
6. Responde con el detalle.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `ticket_id` | Obligatorio, número entero mayor que 0 | El campo 'ticket_id' debe ser un número entero. |

## Respuesta

Título **Ticket <ticket_id>**. Tarjeta con los datos del ticket (`Asunto`, `Descripción`, `Estado`, `Categoría`, `Solicitante`, `Fecha`, `Fecha resuelto`), una línea `Asignación <n>` por cada asignación (`Técnico - estado - fecha`) y una tabla de **Mensajes** (`Fecha`, `Emisor`, `Mensaje`). Si hay más de una asignación, el ticket fue reasignado y las anteriores están `reasignada`.

## Errores

| Caso | Mensaje |
|---|---|
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| El remitente no es Director, técnico ni solicitante | No tienes permiso para ejecutar este comando. |
| No existe un ticket con ese `ticket_id` | No se encontró el ticket con id <ticket_id>. |
| El remitente no es el Director, el técnico asignado ni el solicitante | No tienes permiso sobre este ticket. |

## Criterios de aceptación

- [ ] Muestra el ticket con sus asignaciones y mensajes.
- [ ] Solo lo ve el Director, el técnico asignado o el solicitante.
- [ ] Un id inexistente devuelve error.
- [ ] El comando es de solo lectura.
