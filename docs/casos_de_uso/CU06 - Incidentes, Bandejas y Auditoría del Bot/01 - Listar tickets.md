# 01 · Listar tickets

| Campo | Valor |
|---|---|
| Caso de uso | CU06 · Incidentes, Bandejas y Auditoría del Bot |
| Comando | `LISTAR_TICKET[*]` |
| Acceso | Director, Técnico y Solicitante |
| Actores | Director, Técnico, Docente, Estudiante |

> Diagrama de secuencia: [LISTAR_TICKET](<../../diagramas_secuencia/CU06 - Incidentes, Bandejas y Auditoría del Bot/LISTAR_TICKET.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`, `TECNICO`, `DOCENTE` o `ESTUDIANTE`.

## Pasos

1. El usuario envía `LISTAR_TICKET[*]` o con filtros (`estado`, `categoria_id`, `tecnico_id`, en ese orden).
2. El sistema verifica el rol del remitente.
3. Valida los filtros enviados.
4. Consulta los tickets visibles para el remitente: todos (Director), los que tiene asignados (Técnico) o los suyos (Solicitante).
5. Aplica los filtros combinados con «y».
6. Responde con la bandeja.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `estado` | Opcional, texto entre comillas | El campo 'estado' debe ser un texto entre comillas. |
| `categoria_id` | Opcional, número entero mayor que 0 | El campo 'categoria_id' debe ser un número entero. |
| `tecnico_id` | Opcional, número entero mayor que 0 | El campo 'tecnico_id' debe ser un número entero. |

## Respuesta

Título **Tickets**. Una fila por ticket con las columnas `Id`, `Asunto`, `Estado`, `Categoría`, `Solicitante`, `Técnico` (el de la asignación `activa`) y `Fecha` (`fecha_creacion`, `yyyy-MM-ddTHH:mm:ss`).

## Errores

| Caso | Mensaje |
|---|---|
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| El remitente no es Director, técnico ni solicitante | No tienes permiso para ejecutar este comando. |
| `estado` no es un estado de ticket | El estado '<estado>' no es válido. Estados válidos: nuevo, asignado, en_proceso, pendiente, resuelto, cerrado. |
| La `categoria_id` no existe | No se encontró la categoría con id <categoria_id>. |
| Un remitente que no es Director usa el filtro `tecnico_id` | Solo el Director puede filtrar por técnico. |
| El `tecnico_id` no existe o no es `TECNICO` | El usuario <tecnico_id> no es un técnico. |

## Criterios de aceptación

- [ ] El Director ve todos los tickets.
- [ ] El técnico ve solo los que tiene asignados (asignación `activa`).
- [ ] El solicitante ve solo los suyos.
- [ ] Un ticket reasignado deja de aparecer al técnico anterior.
- [ ] Los filtros se combinan con «y».
- [ ] El comando es de solo lectura.
