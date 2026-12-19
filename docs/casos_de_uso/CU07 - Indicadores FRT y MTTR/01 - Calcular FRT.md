# 01 · Calcular FRT

| Campo | Valor |
|---|---|
| Caso de uso | CU07 · Indicadores FRT y MTTR |
| Comando | `CALCULAR_FRT[*]` |
| Acceso | Director y Técnico |
| Actores | Director, Técnico |

> Diagrama de secuencia: [CALCULAR_FRT](<../../diagramas_secuencia/CU07 - Indicadores FRT y MTTR/CALCULAR_FRT.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR` o `TECNICO`.

## Pasos

1. El usuario envía `CALCULAR_FRT[*]` o `CALCULAR_FRT[desde, hasta]`.
2. El sistema verifica el rol del remitente.
3. Valida el período.
4. Toma los tickets cuya `fecha_creacion` está en el período (de `desde` 00:00:00 a `hasta` 23:59:59, ambos incluidos).
5. Para cada ticket calcula el FRT: `fecha_creacion` del primer `mensaje` con `emisor = tecnico` menos `fecha_creacion` del ticket.
6. Responde con los indicadores.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `desde` | Opcional, fecha `yyyy-MM-dd` entre comillas | El campo 'desde' debe ser una fecha válida con formato yyyy-MM-dd. |
| `hasta` | Opcional, fecha `yyyy-MM-dd` entre comillas | El campo 'hasta' debe ser una fecha válida con formato yyyy-MM-dd. |

## Respuesta

Título **Métricas FRT (First Response Time)**. Tabla `Indicador` / `Valor`:

| Indicador | Valor |
|---|---|
| Tickets en el período | Cantidad de tickets del período |
| Con primera respuesta | Tickets con algún mensaje del técnico |
| Sin respuesta | Tickets del período sin mensaje del técnico |
| FRT promedio | Promedio de los FRT |
| FRT mediana | Mediana de los FRT |
| Respuesta más rápida | Menor FRT |
| Respuesta más lenta | Mayor FRT |

Las duraciones usan el formato `<d> d <h> h <m> min` (`1 d 3 h 20 min`, `3 h 20 min`, `45 min`); si no hay datos, el valor es `N/D`.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| `desde` es posterior a `hasta` | El campo 'desde' no puede ser posterior a 'hasta'. |

## Criterios de aceptación

- [ ] Calcula el FRT de los tickets del período.
- [ ] Un ticket sin mensaje del técnico cuenta como «sin respuesta».
- [ ] Las respuestas del bot no cuentan como primera respuesta.
- [ ] Con un ticket reasignado cuenta la primera respuesta de cualquier técnico.
- [ ] Solo el Director y los técnicos pueden ejecutarlo.
- [ ] No se guarda ningún dato.
