# 02 · Reporte del bot

| Campo | Valor |
|---|---|
| Caso de uso | CU08 · Reportes y Estadísticas |
| Comando | `REPORTE_BOT[*]` |
| Acceso | Director y Técnico |
| Actores | Director, Técnico |

> Diagrama de secuencia: [REPORTE_BOT](<../../diagramas_secuencia/CU08 - Reportes y Estadísticas/REPORTE_BOT.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR` o `TECNICO`.

## Pasos

1. El usuario envía `REPORTE_BOT[*]` o `REPORTE_BOT[desde, hasta]`.
2. El sistema verifica el rol del remitente.
3. Valida el período.
4. Toma las conversaciones cuya `fecha_creacion` está en el período.
5. Cuenta los estados y las FAQ más usadas.
6. Responde con los indicadores.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `desde` | Opcional, fecha `yyyy-MM-dd` entre comillas | El campo 'desde' debe ser una fecha válida con formato yyyy-MM-dd. |
| `hasta` | Opcional, fecha `yyyy-MM-dd` entre comillas | El campo 'hasta' debe ser una fecha válida con formato yyyy-MM-dd. |

## Respuesta

Título **Estadísticas del bot**. Tabla `Indicador` / `Valor` y, debajo, la sección **FAQ más usadas**:

| Indicador | Valor |
|---|---|
| Conversaciones en el período | Total de conversaciones |
| Resueltas por el bot | Conversaciones con `estado = resuelta` |
| Escaladas a ticket | Conversaciones con `estado = escalada` |
| Abiertas | Conversaciones con `estado = abierta` |
| Tasa de resolución del bot | Resueltas ÷ total, con un decimal (`62.5 %`) |
| Tasa de escalamiento | Escaladas ÷ total, con un decimal |

**FAQ más usadas:** las 5 FAQ con más conversaciones (`conversacion.faq_id`), de mayor a menor, con la `pregunta` y `<n> conversaciones`. Si no hay conversaciones en el período, las tasas muestran `N/D`.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| `desde` es posterior a `hasta` | El campo 'desde' no puede ser posterior a 'hasta'. |

## Criterios de aceptación

- [ ] Muestra el total y los estados de las conversaciones del período.
- [ ] Las tasas usan solo las conversaciones marcadas `resuelta` con `BOT_RESOLVER`.
- [ ] Lista las 5 FAQ más usadas.
- [ ] Solo el Director y los técnicos pueden ejecutarlo.
- [ ] No se guarda ningún dato.
