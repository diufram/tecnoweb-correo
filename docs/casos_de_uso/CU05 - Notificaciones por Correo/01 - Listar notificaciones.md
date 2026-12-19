# 01 · Listar notificaciones

| Campo | Valor |
|---|---|
| Caso de uso | CU05 · Notificaciones por Correo |
| Comando | `LISTAR_NOTIFICACION[*]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [LISTAR_NOTIFICACION](<../../diagramas_secuencia/CU05 - Notificaciones por Correo/LISTAR_NOTIFICACION.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.

## Pasos

1. El Director envía `LISTAR_NOTIFICACION[*]` o `LISTAR_NOTIFICACION[ticket_id]`.
2. El sistema verifica que el remitente sea Director.
3. Valida el filtro, si se envió.
4. Si hay `ticket_id`, comprueba que el ticket exista.
5. Consulta las notificaciones enviadas.
6. Responde con la tabla.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `ticket_id` | Opcional, número entero mayor que 0 | El campo 'ticket_id' debe ser un número entero. |

## Respuesta

Título **Notificaciones**. Una fila por notificación con las columnas `Id`, `Ticket`, `Destinatario`, `Asunto` y `Fecha` (`fecha_creacion`, `yyyy-MM-ddTHH:mm:ss`).

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| No existe un ticket con ese `ticket_id` | No se encontró el ticket con id <ticket_id>. |

## Criterios de aceptación

- [ ] Con `[*]` lista todas las notificaciones enviadas.
- [ ] Con `[ticket_id]` lista solo las de ese ticket.
- [ ] Solo el Director puede ejecutarlo.
- [ ] Las notificaciones solo se consultan: no se crean ni se modifican por comando.
