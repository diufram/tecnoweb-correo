# 03 · Listar conversaciones

| Campo | Valor |
|---|---|
| Caso de uso | CU06 · Incidentes, Bandejas y Auditoría del Bot |
| Comando | `LISTAR_CONVERSACION[*]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [LISTAR_CONVERSACION](<../../diagramas_secuencia/CU06 - Incidentes, Bandejas y Auditoría del Bot/LISTAR_CONVERSACION.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.

## Pasos

1. El Director envía `LISTAR_CONVERSACION[*]` o con filtros (`estado`, `faq_id`, en ese orden).
2. El sistema verifica que el remitente sea Director.
3. Valida los filtros enviados.
4. Consulta las conversaciones con el bot.
5. Responde con la tabla.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `estado` | Opcional, texto entre comillas | El campo 'estado' debe ser un texto entre comillas. |
| `faq_id` | Opcional, número entero mayor que 0 | El campo 'faq_id' debe ser un número entero. |

## Respuesta

Título **Conversaciones**. Una fila por conversación con las columnas `Id`, `Correo remitente`, `Estado`, `FAQ usada` (pregunta), `Ticket` (id o vacío) y `Fecha`.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| `estado` no es un estado de conversación | El estado '<estado>' no es válido. Estados válidos: abierta, resuelta, escalada. |
| La `faq_id` no existe | No se encontró la FAQ con id <faq_id>. |

## Criterios de aceptación

- [ ] Lista las conversaciones con el bot, con o sin filtros.
- [ ] Solo el Director puede ejecutarlo.
- [ ] El correo remitente solo lo ve el Director.
- [ ] El comando es de solo lectura.
