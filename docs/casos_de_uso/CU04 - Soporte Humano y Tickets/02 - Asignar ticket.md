# 02 · Asignar ticket

| Campo | Valor |
|---|---|
| Caso de uso | CU04 · Soporte Humano y Tickets |
| Comando | `ASIGNAR_TICKET[ticket_id, tecnico_id]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [ASIGNAR_TICKET](<../../diagramas_secuencia/CU04 - Soporte Humano y Tickets/ASIGNAR_TICKET.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.

## Pasos

1. El Director envía el comando con el ticket y el técnico.
2. El sistema verifica que el remitente sea Director.
3. Valida los campos.
4. Busca el ticket y comprueba que no esté `resuelto` ni `cerrado`.
5. Comprueba que el usuario sea un técnico y que no sea ya el asignado.
6. Marca la asignación anterior `reasignada`, crea la nueva `activa` y, si el ticket estaba `nuevo`, lo pasa a `asignado`; todo en una transacción.
7. Notifica al solicitante y al técnico (CU5).
8. Responde con el resultado.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `ticket_id` | Obligatorio, número entero mayor que 0 | El campo 'ticket_id' debe ser un número entero. |
| `tecnico_id` | Obligatorio, número entero mayor que 0 | El campo 'tecnico_id' debe ser un número entero. |

## Respuesta

Título **Ticket Asignado**. Tabla con las columnas `Ticket`, `Técnico`, `Estado` y `Reasignado` (`sí` / `no`).

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| No existe un ticket con ese `ticket_id` | No se encontró el ticket con id <ticket_id>. |
| El `tecnico_id` no existe o no es `TECNICO` | El usuario <tecnico_id> no es un técnico. |
| El ticket ya está asignado a ese técnico | El ticket ya está asignado a ese técnico. |
| El ticket está `resuelto` o `cerrado` | El ticket está <estado> y no admite cambios. |

## Criterios de aceptación

- [ ] Un ticket `nuevo` queda `asignado` con una asignación `activa`.
- [ ] Al reasignar, la asignación anterior queda `reasignada`.
- [ ] Reasignar un ticket en otro estado no cambia su estado.
- [ ] Solo el Director puede asignar.
- [ ] El solicitante y el técnico reciben un correo.
