# CU7. Indicadores y Métricas de Rendimiento (FRT, MTTR)

Mide la rapidez del soporte humano con dos indicadores, calculados siempre a partir de los datos que ya existen: no hay tablas de métricas. Es de solo lectura. Los reportes y estadísticas generales son del CU8.

## Acceso

| Nivel | Quién | Comandos |
|---|---|---|
| **Roles internos** | `DIRECTOR` o `TECNICO` activo | `CALCULAR_FRT`, `CALCULAR_MTTR` |

Los solicitantes (`DOCENTE`, `ESTUDIANTE`) y los visitantes no pueden ver las métricas.

## Indicadores

| Indicador | Qué mide | Cómo se calcula (por ticket) |
|---|---|---|
| **FRT** (First Response Time) | Cuánto tarda el soporte en dar la primera respuesta | `fecha_creacion` del primer `mensaje` con `emisor = tecnico` en la conversación del ticket − `fecha_creacion` del ticket |
| **MTTR** (Mean Time To Resolution) | Cuánto tarda en resolverse un ticket | `ticket.fecha_resuelto` − `ticket.fecha_creacion` |

- Un ticket sin mensaje del técnico cuenta como **sin respuesta** y no entra en el FRT.
- Un ticket sin `fecha_resuelto` cuenta como **sin resolver** y no entra en el MTTR.
- Las respuestas del bot (`emisor = bot`) no cuentan como primera respuesta.

## Entidades involucradas

`ticket`, `mensaje` y `conversacion` (ver `docs/Diseño conceptual.md`).

| Campo usado | Para qué |
|---|---|
| `ticket.fecha_creacion` | Inicio de ambos cálculos y filtro del período |
| `ticket.fecha_resuelto` | Fin del MTTR |
| `mensaje.emisor` y `mensaje.fecha_creacion` | Primera respuesta del técnico (FRT) |

## Comandos

Sintaxis: `COMANDO[valor1, valor2]`, solo posicional: el orden lo define la declaración del comando. Un valor vacío (`[, , 4]`) significa "no enviado" y solo se permite en campos opcionales. Nombres en español: `VERBO_ENTIDAD`. `[*]` significa "todos".

| Comando | Quién | Descripción |
|---|---|---|
| `CALCULAR_FRT[*]` | Director, Técnico | Calcula el FRT. Filtros opcionales: `desde`, `hasta` |
| `CALCULAR_MTTR[*]` | Director, Técnico | Calcula el MTTR. Filtros opcionales: `desde`, `hasta` |

El período filtra por la `fecha_creacion` del ticket, de `desde` a las 00:00:00 hasta `hasta` a las 23:59:59, ambos incluidos. Sin filtros se consideran todos los tickets.

### Ejemplos

```text
CALCULAR_FRT[*]
CALCULAR_FRT["2026-11-01", "2026-11-30"]
CALCULAR_MTTR[*]
CALCULAR_MTTR["2026-11-01"]
```

## Validaciones de los campos

Solo lo básico: que el campo venga (no nulo) y que sea del tipo correcto. Reglas genéricas en `docs/Comandos globales.md`. Aplican igual a `CALCULAR_FRT` y `CALCULAR_MTTR`.

| Campo | Tipo | Obligatorio | Mensaje si falta | Mensaje si el tipo es incorrecto |
|---|---|---|---|---|
| `desde` | fecha (`yyyy-MM-dd`) | No | — | El campo 'desde' debe ser una fecha válida con formato yyyy-MM-dd. |
| `hasta` | fecha (`yyyy-MM-dd`) | No | — | El campo 'hasta' debe ser una fecha válida con formato yyyy-MM-dd. |

Se usa `[*]` para consultar todo el historial, o los filtros opcionales en lugar del `*`.

## Respuestas exitosas

Tabla de dos columnas, `Indicador` y `Valor`.

**`CALCULAR_FRT`** — título: Métricas FRT (First Response Time)

| Indicador | Valor |
|---|---|
| Tickets en el período | Cantidad de tickets del período |
| Con primera respuesta | Tickets con algún mensaje del técnico |
| Sin respuesta | Tickets del período sin mensaje del técnico |
| FRT promedio | Promedio de los FRT |
| FRT mediana | Mediana de los FRT |
| Respuesta más rápida | Menor FRT |
| Respuesta más lenta | Mayor FRT |

**`CALCULAR_MTTR`** — título: Métricas MTTR (Mean Time To Resolution)

| Indicador | Valor |
|---|---|
| Tickets en el período | Cantidad de tickets del período |
| Resueltos | Tickets con `fecha_resuelto` |
| Sin resolver | Tickets del período sin `fecha_resuelto` |
| MTTR promedio | Promedio de los MTTR |
| MTTR mediana | Mediana de los MTTR |
| Resolución más rápida | Menor MTTR |
| Resolución más lenta | Mayor MTTR |

**Formato de las duraciones:** `<d> d <h> h <m> min`, por ejemplo `1 d 3 h 20 min`; los componentes en cero a la izquierda se omiten (`3 h 20 min`, `45 min`). Si no hay datos para calcular, el valor es `N/D`.

## Respuestas de error

Estructura: título **Error** y el mensaje. La sintaxis de cada comando se consulta con `AYUDA[*]`.

Además de los mensajes de validación de campos, hay errores de negocio:

| Situación | Mensaje |
|---|---|
| El remitente no es un Director o Técnico activo | No tienes permiso para ejecutar este comando. |
| `desde` es posterior a `hasta` | El campo 'desde' no puede ser posterior a 'hasta'. |

## Reglas de negocio

- Solo lectura: ningún comando modifica datos.
- Solo el Director y los técnicos activos ven las métricas.
- Las métricas son globales: incluyen los tickets de todos los técnicos.
- El período se aplica sobre `ticket.fecha_creacion`.
- Con un ticket reasignado, el FRT sigue contando desde la creación hasta la primera respuesta de **cualquier** técnico.
- El FRT y el MTTR se calculan en el momento de la consulta; no se guardan.

## Decisiones tomadas

- **Quién ve las métricas:** Director y técnicos (los roles internos), igual que en el proyecto anterior. Los técnicos ven las métricas de todos, no solo las suyas.
- **Filtros:** solo por período (`desde` y `hasta`). No hay filtro por técnico ni por categoría.
- **Nombres:** `CALCULAR_FRT` y `CALCULAR_MTTR` reemplazan a `METRICAS_FRT` y `METRICAS_MTTR` para seguir el formato `VERBO_ENTIDAD`.

## Pendiente de definir

- Formato visual de las tablas y del correo HTML.
- Si se agregan filtros por técnico y por categoría (por ejemplo, el FRT de un técnico, o de una categoría).
- Si los técnicos deben ver solo sus propias métricas en lugar de las globales.
