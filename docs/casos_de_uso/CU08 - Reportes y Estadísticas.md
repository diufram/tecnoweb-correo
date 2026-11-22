# CU8. Reportes y Estadísticas

Reportes agregados sobre los tickets y sobre el rendimiento del bot. Se calculan en el momento de la consulta con los datos existentes, sin tablas de reportes. Es de solo lectura. Los indicadores de tiempo (FRT y MTTR) son del CU7.

## Acceso

| Nivel | Quién | Comandos |
|---|---|---|
| **Roles internos** | `DIRECTOR` o `TECNICO` | `REPORTE_TICKET`, `REPORTE_BOT` |

Los solicitantes (`DOCENTE`, `ESTUDIANTE`) y los visitantes no pueden ver reportes.

## Entidades involucradas

`ticket`, `categoria`, `asignacion`, `usuario`, `conversacion` y `faq` (ver `docs/Diseño conceptual.md`).

## Comandos

Sintaxis: `COMANDO[valor1, valor2]`, solo posicional: el orden lo define la declaración del comando. Un valor vacío (`[, , 4]`) significa "no enviado" y solo se permite en campos opcionales. Nombres en español: `VERBO_ENTIDAD`. `[*]` significa "todos".

| Comando | Quién | Descripción |
|---|---|---|
| `REPORTE_TICKET[*]` | Director, Técnico | Cuenta los tickets agrupados por un criterio. Filtros opcionales: `agrupar`, `desde`, `hasta` |
| `REPORTE_BOT[*]` | Director, Técnico | Estadísticas de las conversaciones con el bot. Filtros opcionales: `desde`, `hasta` |

Sin `agrupar`, `REPORTE_TICKET` agrupa por `estado`. Sin fechas se considera todo el historial.

### Ejemplos

```text
REPORTE_TICKET[*]
REPORTE_TICKET["categoria"]
REPORTE_TICKET["tecnico", "2026-11-01", "2026-11-30"]
REPORTE_BOT[*]
REPORTE_BOT["2026-11-01", "2026-11-30"]
```

## Validaciones de los campos

Solo lo básico: que el campo venga (no nulo) y que sea del tipo correcto. Reglas genéricas en `docs/Comandos globales.md`. Se usa `[*]` para todo, o los filtros opcionales en lugar del `*`.

| Comando | Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|---|
| `REPORTE_TICKET` | `agrupar` | texto | No | — | El campo 'agrupar' debe ser un texto entre comillas. |
| `REPORTE_TICKET` / `REPORTE_BOT` | `desde` | fecha (`yyyy-MM-dd`) | No | — | El campo 'desde' debe ser una fecha válida con formato yyyy-MM-dd. |
| `REPORTE_TICKET` / `REPORTE_BOT` | `hasta` | fecha (`yyyy-MM-dd`) | No | — | El campo 'hasta' debe ser una fecha válida con formato yyyy-MM-dd. |

## Reporte de tickets (`REPORTE_TICKET`)

Agrupa los tickets cuya `fecha_creacion` está en el período (de `desde` a las 00:00:00 hasta `hasta` a las 23:59:59, ambos incluidos).

| Valor de `agrupar` | Cada fila es | Valor de la fila |
|---|---|---|
| `estado` (por defecto) | Un estado del ticket | `nuevo`, `asignado`, `pendiente`, `en_proceso`, `resuelto`, `cerrado` |
| `categoria` | Una categoría | Nombre de la categoría, o `Sin categoría` si el ticket no tiene |
| `tecnico` | Un técnico | Nombre y apellido del técnico con la asignación `activa`, o `Sin asignar` |

Respuesta: título **Tickets por <criterio>** y tabla:

| Columna | Contenido |
|---|---|
| `Grupo` | El valor de la fila (según el criterio) |
| `Tickets` | Cantidad de tickets del grupo |
| `Resueltos` | Tickets del grupo con `fecha_resuelto` |
| `Porcentaje` | Tickets del grupo ÷ total de tickets del período, con un decimal (`45.5 %`) |

Las filas se ordenan de más a menos tickets y termina con una fila `Total`. Sin tickets en el período, la tabla solo tiene la fila `Total` con ceros.

## Reporte del bot (`REPORTE_BOT`)

Considera las conversaciones cuya `fecha_creacion` está en el período.

Respuesta: título **Estadísticas del bot**, la tabla de indicadores y, debajo, la sección **FAQ más usadas** (una línea por FAQ con su cantidad de conversaciones).

**Indicadores** (`Indicador` y `Valor`)

| Indicador | Valor |
|---|---|
| Conversaciones en el período | Total de conversaciones |
| Resueltas por el bot | Conversaciones con `estado = resuelta` |
| Escaladas a ticket | Conversaciones con `estado = escalada` |
| Abiertas | Conversaciones con `estado = abierta` |
| Tasa de resolución del bot | Resueltas ÷ total, con un decimal (`62.5 %`) |
| Tasa de escalamiento | Escaladas ÷ total, con un decimal |

**FAQ más usadas** (la `pregunta` y `<n> conversaciones`): las 5 FAQ con más conversaciones (`conversacion.faq_id`), de mayor a menor. Muestra la `pregunta` de la FAQ.

Si no hay conversaciones en el período, las tasas muestran `N/D`.

## Respuestas de error

Estructura: título **Error** y el mensaje. La sintaxis de cada comando se consulta con `AYUDA[*]`.

Además de los mensajes de validación de campos, hay errores de negocio:

| Comando | Situación | Mensaje |
|---|---|---|
| Ambos | El remitente no tiene el rol `DIRECTOR` ni `TECNICO` | No tienes permiso para ejecutar este comando. |
| `REPORTE_TICKET` | `agrupar` no es un criterio válido | El valor de 'agrupar' no es válido. Valores válidos: estado, categoria, tecnico. |
| Ambos | `desde` es posterior a `hasta` | El campo 'desde' no puede ser posterior a 'hasta'. |

## Reglas de negocio

- Solo lectura: ningún comando modifica datos.
- Solo el Director y los técnicos ven los reportes, y son globales (incluyen a todos).
- Los reportes se calculan en el momento de la consulta; no se guardan.
- `Resueltos` cuenta tickets con `fecha_resuelto`, incluidos los ya `cerrado`.
- Los porcentajes se calculan sobre el total del período y se redondean a un decimal.
- La tasa de resolución del bot usa solo conversaciones marcadas `resuelta` con `BOT_RESOLVER` (CU2), no las que simplemente respondió una FAQ.

## Decisiones tomadas

- **Quién ve los reportes:** Director y técnicos, como en el CU7.
- **Criterios de agrupación:** estado, categoría y técnico. Se quitó la prioridad del proyecto anterior porque el modelo ya no la tiene.
- **Reporte del bot:** se agrega `REPORTE_BOT` para dar el seguimiento de la resolución del bot que pide este caso de uso; no existía en el proyecto anterior.
- **Nombres:** `REPORTE_TICKET` (singular, antes `REPORTE_TICKETS`) y `REPORTE_BOT`. Son una excepción al formato `VERBO_ENTIDAD`: los comandos de reporte van como `REPORTE_<ENTIDAD>`.

## Pendiente de definir

- Formato visual de las tablas y del correo HTML.
- Si los reportes incluyen un gráfico (el proyecto anterior tenía librerías de gráficos) o solo tablas.
- Más criterios de agrupación (por ejemplo, por solicitante o por rol).
