# Diseño conceptual (v1)

Sin datos de Moodle (integración posterior). FRT y MTTR se calculan desde las fechas del ticket.

**Campos de auditoría:** todas las tablas llevan `fecha_creacion` y `fecha_actualizacion`. No hay borrado lógico por fecha; donde hace falta se usa `activo`. Por eso no se repiten campos como `fecha`, `fecha_inicio` o `fecha_asignacion`; solo quedan fechas con significado propio (`fecha_resuelto`).

**Tipos:** los valores acotados (estado, emisor) se guardan como `string`; el manejo de valores permitidos se define después.

## Diagrama entidad-relación

```mermaid
erDiagram
    ROL ||--o{ USUARIO : tiene
    USUARIO ||--o{ TICKET : solicita
    CATEGORIA ||--o{ TICKET : clasifica
    USUARIO ||--o{ ASIGNACION : atiende
    TICKET ||--|{ ASIGNACION : asignada
    TICKET ||--o{ NOTIFICACION : notifica
    CONVERSACION ||--o| TICKET : escala_a
    FAQ |o--o{ CONVERSACION : resuelve
    CONVERSACION ||--|{ MENSAJE : contiene
    MENSAJE ||--o{ ADJUNTO : incluye

    ROL {
        string nombre
        datetime fecha_creacion
        datetime fecha_actualizacion
    }
    USUARIO {
        int rol_id FK
        string nombre
        string apellido
        string correo
        string contrasenia
        boolean activo
        datetime fecha_creacion
        datetime fecha_actualizacion
    }
    CATEGORIA {
        string nombre
        string descripcion
        boolean activo
        datetime fecha_creacion
        datetime fecha_actualizacion
    }
    FAQ {
        string pregunta
        string respuesta
        boolean activo
        datetime fecha_creacion
        datetime fecha_actualizacion
    }
    TICKET {
        int conversacion_id FK
        int solicitante_id FK
        int categoria_id FK
        string asunto
        string descripcion
        string estado
        datetime fecha_resuelto
        datetime fecha_creacion
        datetime fecha_actualizacion
    }
    ASIGNACION {
        int usuario_id FK
        int ticket_id FK
        string estado
        datetime fecha_creacion
        datetime fecha_actualizacion
    }
    NOTIFICACION {
        int ticket_id FK
        string asunto
        string cuerpo
        string destinatario_correo
        datetime fecha_creacion
        datetime fecha_actualizacion
    }
    CONVERSACION {
        int faq_id FK
        string correo_remitente
        string estado
        datetime fecha_creacion
        datetime fecha_actualizacion
    }
    MENSAJE {
        int conversacion_id FK
        string emisor
        string contenido
        string correo_id_mensaje
        datetime fecha_creacion
        datetime fecha_actualizacion
    }
    ADJUNTO {
        int mensaje_id FK
        string nombre_original
        string ruta
        datetime fecha_creacion
        datetime fecha_actualizacion
    }
```

## Entidades y atributos propios

(Además de los 2 campos de auditoría.)

| Entidad | Atributos |
|---|---|
| **rol** | nombre |
| **usuario** | rol_id, nombre, apellido, correo, contrasenia, activo |
| **categoria** | nombre, descripcion, activo |
| **faq** | pregunta, respuesta, activo |
| **ticket** | conversacion_id, solicitante_id, categoria_id, asunto, descripcion, estado, fecha_resuelto |
| **asignacion** | usuario_id, ticket_id, estado |
| **notificacion** | ticket_id, asunto, cuerpo, destinatario_correo |
| **conversacion** | faq_id (nulo si no la resolvió una FAQ), correo_remitente, estado |
| **mensaje** | conversacion_id, emisor, contenido, correo_id_mensaje |
| **adjunto** | mensaje_id, nombre_original, ruta |

Valores previstos (a definir): ticket.estado = nuevo, asignado, en_proceso, pendiente, resuelto, cerrado; conversacion.estado = abierta, resuelta, escalada; asignacion.estado = activa, reasignada; mensaje.emisor = visitante, docente, estudiante, tecnico, bot.

## Relaciones y cardinalidades

| Relación | Cardinalidad |
|---|---|
| rol — usuario (tiene) | 1 a 0..* |
| usuario — ticket (solicita) | 1 a 0..* |
| categoria — ticket (clasifica) | 1 a 0..* |
| usuario — asignacion (atiende) | 1 a 0..* |
| ticket — asignacion (asignada) | 1 a 1..* |
| ticket — notificacion (notifica) | 1 a 0..* |
| conversacion — ticket (escala a) | 1 a 0..1 |
| faq — conversacion (resuelve) | 0..1 a 0..* |
| conversacion — mensaje (contiene) | 1 a 1..* |
| mensaje — adjunto (incluye) | 1 a 0..* |

## Tablas intermedias

La relación **usuario — ticket** es de muchos a muchos y se resuelve con una tabla intermedia:

| Tabla intermedia | Relaciona | Llaves foráneas | Atributos propios | Qué representa |
|---|---|---|---|---|
| **asignacion** | usuario ↔ ticket | usuario_id, ticket_id | estado | Qué técnico atiende cada ticket (puede reasignarse: 1..*); la fecha de asignación es su `fecha_creacion` |

## Cobertura por caso de uso

| CU | Entidades |
|---|---|
| CU1 Usuarios | rol, usuario |
| CU2 Widget de chat | conversacion, mensaje |
| CU3 Lenguaje natural / base de conocimiento | faq (la base de conocimiento que consulta el bot), conversacion.faq_id (qué FAQ respondió) y conversacion.estado (si el bot la resolvió) |
| CU4 Soporte humano / tickets | ticket, asignacion, conversacion (escala a) |
| CU5 Correo / hilos | notificacion, mensaje (`correo_id_mensaje` marca los que son correo), adjunto |
| CU6 Incidentes / bandejas / auditoría | ticket + asignacion (bandejas), conversacion/mensaje (auditoría del bot) |
| CU7 FRT, MTTR | FRT: `fecha_creacion` del primer mensaje con `emisor = tecnico` − `fecha_creacion` del ticket; MTTR: `fecha_resuelto` − `fecha_creacion` |
| CU8 Reportes | consultas sobre ticket, categoria, conversacion (`estado` = resuelta por el bot o escalada) |

## Notas

- **Solicitante:** el ticket lo crea un `usuario` con rol Docente o Estudiante (`solicitante_id`); por eso no se guardan nombre ni correo en el ticket.
- **Visitante:** no tiene cuenta ni fila en `usuario`. La conversación con el bot no guarda un usuario sino el `correo_remitente`, con el que se identifica la conversación de un visitante (`nueva` en `false` continúa la última de ese correo). Si las FAQ no resuelven, el usuario inicia sesión y abre el ticket (`ticket.solicitante_id`); el ticket enlaza la conversación que lo originó.
- Los correos de notificación se envían al correo del solicitante; su fecha de envío es la `fecha_creacion` de la notificación.
- `categoria` clasifica tickets; `faq` no tiene categoría en este modelo.
- **Mensajes del ticket:** no tienen tabla propia. Las respuestas por correo y del técnico son `mensaje` de la misma conversación que originó el ticket (todo ticket nace de una conversación).
- **Estado de la conversación:** `abierta` al crearse, `resuelta` cuando el usuario ejecuta `BOT_RESOLVER`, `escalada` cuando se crea su ticket. `faq_id` dice qué FAQ respondió y `estado` dice si funcionó.
- **Derivados (sin campo propio):** mensaje por correo si tiene `correo_id_mensaje` (si no, widget).
- **Quién escribe cada mensaje:** lo dice `emisor`, que guarda el rol de quien escribe: `visitante` (sin cuenta), `docente`, `estudiante`, `tecnico` o `bot` (`contenido` es la respuesta construida con las FAQ). Así el historial muestra quién habló. No hay `usuario_id` en el mensaje: el solicitante es `ticket.solicitante_id` y el técnico es el de `asignacion`.
- **Reasignación:** cada vez que se asigna un técnico se crea una nueva `asignacion` con `estado = activa` y la anterior pasa a `reasignada` (en la misma transacción). Un ticket fue reasignado si tiene alguna asignación `reasignada`; el técnico vigente es el de la asignación `activa`.
