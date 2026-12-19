# 02 · Resolver conversación

| Campo | Valor |
|---|---|
| Caso de uso | CU02 · Widget de Chat en Moodle |
| Comando | `BOT_RESOLVER[conversacion_id]` |
| Acceso | Público |
| Actores | Visitante, Docente, Estudiante |

> Diagrama de secuencia: [BOT_RESOLVER](<../../diagramas_secuencia/CU02 - Widget de Chat en Moodle/BOT_RESOLVER.md>)

## Precondiciones

- Ninguna: cualquier remitente puede ejecutarlo.
- La conversación existe, es del mismo correo remitente y está `abierta`.

## Pasos

1. El usuario envía el correo con el comando en el Asunto.
2. El sistema valida el campo.
3. Busca la conversación y comprueba que sea del remitente y esté `abierta`.
4. Cambia `conversacion.estado` a `resuelta`.
5. Responde con el id y el estado.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `conversacion_id` | Obligatorio, número entero mayor que 0 | El campo 'conversacion_id' debe ser un número entero. |

## Respuesta

Título **Conversación Resuelta**. Tabla con las columnas `Conversación` (id) y `Estado` (`resuelta`). Texto fijo: «Gracias por confirmar. Si necesitas algo más, usa PREGUNTAR_BOT[true, "..."].»

## Errores

| Caso | Mensaje |
|---|---|
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| La conversación no existe o no pertenece a ese remitente | No se encontró la conversación <conversacion_id>. |
| La conversación está `escalada` | La conversación ya fue escalada a un ticket y no puede marcarse como resuelta. |
| La conversación ya está `resuelta` | La conversación ya está marcada como resuelta. |

## Criterios de aceptación

- [ ] Una conversación `abierta` del remitente pasa a `resuelta`.
- [ ] Solo cambia `conversacion.estado`.
- [ ] Nadie puede resolver la conversación de otro correo.
- [ ] Una conversación `escalada` o ya `resuelta` se rechaza.
