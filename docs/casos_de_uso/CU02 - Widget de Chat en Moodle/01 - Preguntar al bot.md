# 01 · Preguntar al bot

| Campo | Valor |
|---|---|
| Caso de uso | CU02 · Widget de Chat en Moodle |
| Comando | `PREGUNTAR_BOT[nueva, texto]` |
| Acceso | Público |
| Actores | Visitante, Docente, Estudiante |

> Diagrama de secuencia: [PREGUNTAR_BOT](<../../diagramas_secuencia/CU02 - Widget de Chat en Moodle/PREGUNTAR_BOT.md>)

## Precondiciones

- Ninguna: cualquier remitente puede ejecutarlo, esté registrado o no.

## Pasos

1. El usuario envía el correo con el comando en el Asunto.
2. El sistema valida los campos y comprueba el límite de 20 consultas por hora del remitente.
3. Si `nueva` es `true`, crea una conversación con el correo del remitente. Si es `false`, usa la última conversación de ese correo.
4. Arma la consulta con las **FAQ activas** y los últimos 3 mensajes de la conversación (si es continuación).
5. Guarda, en una sola transacción, el mensaje de quien pregunta (`emisor` = `docente` o `estudiante` si el remitente está registrado y activo; `visitante` si no) y el del bot (`emisor` = `bot`).
6. Valida el `faq_id` que devolvió el modelo contra las FAQ activas. Si es válido, actualiza `conversacion.faq_id`; si el modelo no usó ninguna FAQ o el id no está entre las activas, lo ignora y la conversación no cambia.
7. Responde con la pregunta, la respuesta del bot y el id de la conversación.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `nueva` | Obligatorio, `true` o `false` sin comillas | El campo 'nueva' debe ser true o false. |
| `texto` | Obligatorio, texto de 5 a 500 caracteres | El campo 'texto' debe tener entre 5 y 500 caracteres. |

## Respuesta

Título **Bot de Ayuda**. Tabla con las columnas `Conversación` (id), `Pregunta` y `Respuesta`. Debajo, una pista fija con el id real de la conversación:

```text
Para continuar: PREGUNTAR_BOT[false, "..."]
Si resolvió tu problema: BOT_RESOLVER[15]
Si no resolvió tu problema, crea un ticket: CREAR_TICKET[15, "...", "..."]
Para crear un ticket debes estar registrado como docente o estudiante. Si no tienes cuenta: REGISTRAR_SOLICITANTE[...]
```

Los mensajes fijos del bot (fuera de tema, falla del modelo, consulta sin FAQ) están en `CU02.md`.

## Errores

| Caso | Mensaje |
|---|---|
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| Superó 20 consultas en la última hora (contadas por `correo_remitente`) | Alcanzaste el límite de 20 consultas por hora. Intenta más tarde o abre un ticket. |
| `nueva` en `false` y no hay conversación previa | No hay una conversación previa. Usa PREGUNTAR_BOT[true, "..."]. |
| `nueva` en `false` y la última conversación está `escalada` | Tu última conversación ya fue escalada al ticket <ticket>. Usa RESPONDER_TICKET[<ticket>, "..."]. |
| `nueva` en `false` y la última conversación está `resuelta` | Tu última conversación ya está resuelta. Usa PREGUNTAR_BOT[true, "..."]. |

## Criterios de aceptación

- [ ] `nueva` en `true` abre una conversación `abierta` con el correo del remitente.
- [ ] `nueva` en `false` continúa solo la última conversación de ese mismo correo.
- [ ] Se guardan la pregunta y la respuesta del bot.
- [ ] La respuesta incluye siempre el id de la conversación.
- [ ] Si falla el modelo de lenguaje, la pregunta y el mensaje de respaldo igual se guardan.
- [ ] Al superar 20 consultas por hora se rechaza el comando.
