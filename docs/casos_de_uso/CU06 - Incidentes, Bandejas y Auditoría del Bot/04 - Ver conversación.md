# 04 · Ver conversación

| Campo | Valor |
|---|---|
| Caso de uso | CU06 · Incidentes, Bandejas y Auditoría del Bot |
| Comando | `MOSTRAR_CONVERSACION[conversacion_id]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [MOSTRAR_CONVERSACION](<../../diagramas_secuencia/CU06 - Incidentes, Bandejas y Auditoría del Bot/MOSTRAR_CONVERSACION.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.

## Pasos

1. El Director envía el comando con el id de la conversación.
2. El sistema verifica que el remitente sea Director.
3. Valida el campo.
4. Busca la conversación con su FAQ y su ticket.
5. Consulta sus mensajes.
6. Responde con el detalle.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `conversacion_id` | Obligatorio, número entero mayor que 0 | El campo 'conversacion_id' debe ser un número entero. |

## Respuesta

Título **Conversación <conversacion_id>**. Tarjeta con los datos (`Correo remitente`, `Estado`, `FAQ usada`, `Ticket`, `Fecha`) y una tabla de **Mensajes** (`Fecha`, `Emisor`, `Mensaje`).

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| No existe una conversación con ese `conversacion_id` | No se encontró la conversación <conversacion_id>. |

## Criterios de aceptación

- [ ] Muestra la conversación con todos sus mensajes y la FAQ usada.
- [ ] Solo el Director puede ejecutarlo.
- [ ] Un id inexistente devuelve error.
- [ ] El comando es de solo lectura.
