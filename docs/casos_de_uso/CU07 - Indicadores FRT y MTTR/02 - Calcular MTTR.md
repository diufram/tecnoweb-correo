# 02 · Calcular MTTR

| Campo | Valor |
|---|---|
| Caso de uso | CU07 · Indicadores FRT y MTTR |
| Comando | `CALCULAR_MTTR[*]` |
| Acceso | Director y Técnico |
| Actores | Director, Técnico |

> Diagrama de secuencia: [CALCULAR_MTTR](<../../diagramas_secuencia/CU07 - Indicadores FRT y MTTR/CALCULAR_MTTR.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR` o `TECNICO`.

## Pasos

1. El usuario envía `CALCULAR_MTTR[*]` o `CALCULAR_MTTR[desde, hasta]`.
2. El sistema verifica el rol del remitente.
3. Valida el período.
4. Toma los tickets cuya `fecha_creacion` está en el período (de `desde` 00:00:00 a `hasta` 23:59:59, ambos incluidos).
5. Para cada ticket resuelto calcula el MTTR: `fecha_resuelto` menos `fecha_creacion`.
6. Responde con los indicadores.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `desde` | Opcional, fecha `yyyy-MM-dd` entre comillas | El campo 'desde' debe ser una fecha válida con formato yyyy-MM-dd. |
| `hasta` | Opcional, fecha `yyyy-MM-dd` entre comillas | El campo 'hasta' debe ser una fecha válida con formato yyyy-MM-dd. |

## Respuesta

Título **Métricas MTTR (Mean Time To Resolution)**. Tabla `Indicador` / `Valor`:

| Indicador | Valor |
|---|---|
| Tickets en el período | Cantidad de tickets del período |
| Resueltos | Tickets con `fecha_resuelto` |
| Sin resolver | Tickets del período sin `fecha_resuelto` |
| MTTR promedio | Promedio de los MTTR |
| MTTR mediana | Mediana de los MTTR |
| Resolución más rápida | Menor MTTR |
| Resolución más lenta | Mayor MTTR |

Las duraciones usan el formato `<d> d <h> h <m> min`; si no hay datos, el valor es `N/D`.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| `desde` es posterior a `hasta` | El campo 'desde' no puede ser posterior a 'hasta'. |

## Criterios de aceptación

- [ ] Calcula el MTTR de los tickets del período.
- [ ] Un ticket sin `fecha_resuelto` cuenta como «sin resolver».
- [ ] Solo el Director y los técnicos pueden ejecutarlo.
- [ ] Las métricas son globales: incluyen todos los tickets.
- [ ] No se guarda ningún dato.
