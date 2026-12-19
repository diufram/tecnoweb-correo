# 01 · Reporte de tickets

| Campo | Valor |
|---|---|
| Caso de uso | CU08 · Reportes y Estadísticas |
| Comando | `REPORTE_TICKET[*]` |
| Acceso | Director y Técnico |
| Actores | Director, Técnico |

> Diagrama de secuencia: [REPORTE_TICKET](<../../diagramas_secuencia/CU08 - Reportes y Estadísticas/REPORTE_TICKET.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR` o `TECNICO`.

## Pasos

1. El usuario envía `REPORTE_TICKET[*]` o con filtros (`agrupar`, `desde`, `hasta`, en ese orden).
2. El sistema verifica el rol del remitente.
3. Valida los filtros y el criterio de agrupación (por defecto `estado`).
4. Toma los tickets cuya `fecha_creacion` está en el período (de `desde` 00:00:00 a `hasta` 23:59:59, ambos incluidos).
5. Los agrupa por el criterio y calcula cantidad, resueltos y porcentaje.
6. Responde con la tabla.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `agrupar` | Opcional, texto entre comillas: `estado`, `categoria` o `tecnico` | El campo 'agrupar' debe ser un texto entre comillas. |
| `desde` | Opcional, fecha `yyyy-MM-dd` entre comillas | El campo 'desde' debe ser una fecha válida con formato yyyy-MM-dd. |
| `hasta` | Opcional, fecha `yyyy-MM-dd` entre comillas | El campo 'hasta' debe ser una fecha válida con formato yyyy-MM-dd. |

## Respuesta

Título **Tickets por <criterio>**. Tabla:

| Columna | Contenido |
|---|---|
| `Grupo` | El valor de la fila (según el criterio) |
| `Tickets` | Cantidad de tickets del grupo |
| `Resueltos` | Tickets del grupo con `fecha_resuelto` |
| `Porcentaje` | Tickets del grupo ÷ total del período, con un decimal (`45.5 %`) |

Criterios: `estado` (un estado del ticket), `categoria` (nombre o `Sin categoría`) y `tecnico` (nombre y apellido del técnico con la asignación `activa`, o `Sin asignar`). Las filas se ordenan de más a menos tickets y termina con una fila `Total`. Sin tickets en el período, la tabla solo tiene la fila `Total` con ceros.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| `desde` es posterior a `hasta` | El campo 'desde' no puede ser posterior a 'hasta'. |
| `agrupar` no es un criterio válido | El valor de 'agrupar' no es válido. Valores válidos: estado, categoria, tecnico. |

## Criterios de aceptación

- [ ] Sin `agrupar` agrupa por `estado`.
- [ ] Cada fila muestra cantidad, resueltos y porcentaje.
- [ ] La tabla termina con una fila `Total`.
- [ ] `Resueltos` incluye los tickets ya `cerrado`.
- [ ] Solo el Director y los técnicos pueden ejecutarlo.
- [ ] No se guarda ningún dato.
