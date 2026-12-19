# Lógica de la base de datos: Plataforma de soporte integrada con Moodle

Este documento explica cómo funciona la base de datos de la plataforma de soporte. El punto de entrada es un widget bot dentro de Moodle. Cuando el bot no resuelve la consulta, el caso se escala a un ticket que atiende el equipo de soporte.

Los valores que aparecen entre comillas simples (`'VALOR'`) son los únicos que admite cada campo.

---

## 1. Actores y roles

La tabla `rol` separa a los usuarios internos de los externos mediante el campo `es_interno`.

| rol.nombre | es_interno | usuario.sesion | usuario.contrasenia | Cómo interactúa |
|---|---|---|---|---|
| `'DIRECTOR'` | TRUE | TRUE | Obligatoria (hash) | Plataforma web de soporte |
| `'TECNICO'` | TRUE | TRUE | Obligatoria (hash) | Plataforma web de soporte |
| `'DOCENTE'` | FALSE | FALSE | NULL | Widget bot en Moodle y correo |
| `'ESTUDIANTE'` | FALSE | FALSE | NULL | Widget bot en Moodle y correo |
| `'VISITANTE'` | FALSE | FALSE | NULL | Widget bot y correo |

**Reglas**

- **RN-01.** Solo los usuarios internos (DIRECTOR y TECNICO) inician sesión en la plataforma.
- **RN-02.** Los usuarios externos nunca ven el ticket en la web. Interactúan solo con el bot y, después del escalado, por correo.
- **RN-03.** Cada usuario se identifica de forma única por su `ci` y por su `correo`. Los dos campos son UNIQUE: no pueden existir dos usuarios con el mismo CI ni con el mismo correo. Antes de crear un usuario se busca por `ci` y por `correo`; si alguno ya existe, se reutiliza ese usuario en lugar de crear otro.
- **RN-04.** Un usuario no se elimina. Se desactiva con `activo = FALSE` para no romper la integridad referencial.

---

## 2. Configuración previa (catálogos)

El DIRECTOR configura estos datos antes de que el sistema opere.

| Tabla | Para qué sirve |
|---|---|
| `categoria` | Temas de soporte (por ejemplo, acceso a Moodle, entregas o calificaciones). `descripcion` sirve también como contexto para el clasificador del bot. |
| `prioridad` | Niveles de severidad. `peso_nivel` (1..n) ordena la cola de atención y `sla_horas_resolucion` es el tiempo máximo comprometido. |
| `usuario_categoria` | Qué categorías sabe atender cada técnico o director. Guarda `asignado_en`. |
| `usuario_prioridad` | Qué prioridades puede atender cada técnico o director. Guarda `asignado_en`. |
| `faq` | Base de conocimientos del bot, redactada por un usuario interno. El bot solo consulta las que tienen `activo = TRUE`. |

- **RN-05.** Una categoría o prioridad con `activo = FALSE` no se usa en tickets nuevos, pero se conserva en los tickets antiguos.

---

## 3. Conversación con el bot

### 3.1 Tablas

**`interaccion_bot`**: una fila por cada conversación.

| Campo | Uso |
|---|---|
| `id` | Identificador de la conversación. |
| `usuario_id` | Usuario de Moodle que conversa. Es **NULL para un visitante anónimo**, porque la relación es 0..1. |
| `estado` | Resultado de la conversación: `'NO_RESUELTO'`, `'RESUELTO'` o `'ESCALADO'` (sección 3.3). |
| `fecha_creacion` | Momento en que se abre el widget. |

**`interaccion_mensaje`**: cada mensaje de la conversación.

| Campo | Uso |
|---|---|
| `id` | Identificador del mensaje. |
| `interaccion_bot_id` | Conversación a la que pertenece. |
| `orden` | Número correlativo dentro de la conversación: **empieza en 1 y sube de uno en uno hasta n**. |
| `origen` | **Indica únicamente quién envió el mensaje**: `'USUARIO'` o `'BOT'`. |
| `contenido` | Texto del mensaje. |
| `fecha_creacion` | Fecha y hora del mensaje. |

### 3.2 Reglas de `orden` y `origen`

- **RN-06.** `orden` se reinicia en cada conversación. El primer mensaje guardado es `orden = 1` y cada mensaje nuevo toma `MAX(orden) + 1` dentro de la misma `interaccion_bot`.
- **RN-07.** El **backend** asigna el valor de `orden` dentro de una transacción. Nunca lo envía el frontend.
- **RN-08.** La combinación (`interaccion_bot_id`, `orden`) es **única**, sin huecos ni repetidos.
- **RN-09.** `origen` solo admite `'USUARIO'` o `'BOT'`. No guarda otra información, como el tipo de mensaje o la confianza del bot.
- **RN-10.** Para mostrar la conversación se ordena por `orden ASC`.

**Ejemplo**

| orden | origen | contenido |
|---|---|---|
| 1 | `'BOT'` | Hola, ¿en qué te puedo ayudar? |
| 2 | `'USUARIO'` | No puedo subir mi tarea en el curso de Cálculo. |
| 3 | `'BOT'` | Revisa que el archivo pese menos de 20 MB… |
| 4 | `'USUARIO'` | Ya lo hice y sigue fallando. |
| 5 | `'BOT'` | Voy a derivar tu caso al equipo de soporte. ¿Cuál es tu correo? |
| 6 | `'USUARIO'` | juan@uagrm.edu.bo |

### 3.3 Cómo termina una conversación

`interaccion_bot.estado` admite tres valores:

| estado | Significado | ¿Genera ticket? |
|---|---|---|
| `'NO_RESUELTO'` | Valor inicial al abrir el widget. Si la conversación termina así, el usuario la abandonó sin solución y sin escalar. | No |
| `'RESUELTO'` | El usuario confirmó que el bot resolvió su duda. | No |
| `'ESCALADO'` | El bot no pudo resolverla y se creó un ticket (sección 4). | Sí |

- **RN-11.** Toda conversación nace en `'NO_RESUELTO'`.
- **RN-12.** Desde `'NO_RESUELTO'` solo se puede pasar a `'RESUELTO'` o a `'ESCALADO'`. Ambos son estados finales.
- **RN-13.** Una conversación en `'ESCALADO'` tiene exactamente un ticket que la referencia. Una en `'RESUELTO'` o `'NO_RESUELTO'` no tiene ninguno.

**Métricas del bot**

- **Tasa de resolución** = conversaciones `'RESUELTO'` / total de conversaciones.
- **Tasa de escalado** = conversaciones `'ESCALADO'` / total de conversaciones.
- **Tasa de abandono** = conversaciones que quedaron en `'NO_RESUELTO'` / total de conversaciones.

---

## 4. Escalado: creación del ticket

Cuando el bot no puede resolver la consulta, sigue estos pasos:

1. **Identifica al solicitante.** `ticket.solicitante_id` es NOT NULL, así que:
   - si la conversación ya tiene `usuario_id`, se usa ese usuario;
   - si es un visitante, el bot le pide su CI y su correo. Busca un `usuario` con ese `ci` o ese `correo` (RN-03) y lo reutiliza; si no existe, crea uno con rol `'VISITANTE'`. Después se actualiza `interaccion_bot.usuario_id`.
   - si el CI pertenece a un usuario y el correo a otro distinto, no se crea el ticket: el bot le pide al usuario que revise sus datos.
2. **Crea el `ticket`:**

| Campo | Valor al crear |
|---|---|
| `codigo` | Autogenerado, por ejemplo `TCK-105`. |
| `interaccion_bot_id` | La conversación de origen. |
| `solicitante_id` | El usuario del paso 1. |
| `tecnico_asignado_id` | `NULL` |
| `prioridad_id` | La prioridad determinada por el bot o por las reglas. |
| `asunto` | Resumen del problema. También es el asunto del correo. |
| `descripcion` | Problema consolidado por el bot a partir de la conversación. |
| `estado` | `'EN_ESPERA'` |
| `fecha_creacion` | Ahora. Es el t₀ del SLA. |

3. **Cierra la conversación:** cambia `interaccion_bot.estado` a `'ESCALADO'`. Este paso va en la misma transacción que la creación del ticket.
4. **Clasifica:** inserta una o varias filas en `ticket_categoria`.
5. **Abre el hilo de correo:** envía el primer correo al solicitante con el `codigo` en el asunto y guarda su Message-ID en `ticket.correo_hilo`.
6. **Registra:** crea una fila en `ticket_historial` (evento `CREACION`) y una `notificacion` del tipo `TICKET_NUEVO`.
7. **Asigna:** ejecuta el algoritmo de asignación (sección 5).

---

## 5. Asignación del ticket

### 5.1 Tablas y valores

**`asignacion`**: cada trámite de asignación de un ticket.

| Campo | Valores |
|---|---|
| `estado` | `'PENDIENTE'`, `'APROBADA'`, `'RECHAZADA'` |
| `tipo_origen` | `'AUTOMATICA'` *(valor nuevo propuesto)*, `'ASIGNACION_DIRECTA'`, `'SOLICITUD_TECNICO'` |
| `motivo_solicitud` | Justificación. En una asignación automática guarda el puntaje del elegido. |
| `motivo_resolucion` | Observación del director al aprobar o rechazar. |

**`usuario_asignacion`**: quién participa en cada trámite.

| rol_participacion | Quién es |
|---|---|
| `'SOLICITANTE'` | El técnico que pide tomar o derivar el ticket. |
| `'TECNICO_ASIGNADO'` | Quien atenderá el ticket. |
| `'APROBADOR'` | El director que aprueba o rechaza. |

### 5.2 Los tres caminos

| tipo_origen | Quién la inicia | Estado inicial | Participantes |
|---|---|---|---|
| `'AUTOMATICA'` | El sistema, al crear el ticket | `'APROBADA'` | TECNICO_ASIGNADO |
| `'ASIGNACION_DIRECTA'` | Un director | `'APROBADA'` | APROBADOR y TECNICO_ASIGNADO |
| `'SOLICITUD_TECNICO'` | Un técnico que pide tomar el ticket o derivarlo | `'PENDIENTE'` | SOLICITANTE, TECNICO_ASIGNADO y, al resolverse, APROBADOR |

- **RN-14.** Solo una asignación `'APROBADA'` cambia `ticket.tecnico_asignado_id`. Es la única fuente de verdad sobre quién atiende el ticket.
- **RN-15.** Una asignación `'RECHAZADA'` no modifica el ticket. Su `motivo_resolucion` es obligatorio.
- **RN-16.** Un ticket solo puede tener una asignación `'PENDIENTE'` a la vez.

### 5.3 Algoritmo de asignación automática

**Paso 1: filtrar por capacidad.** Un usuario es candidato si:

- tiene `activo = TRUE` y rol `'TECNICO'`;
- tiene en `usuario_categoria` las categorías del ticket (`ticket_categoria`). Primero se buscan los que cubren **todas**; si no hay ninguno, los que cubren **al menos una**, ordenados por cuántas cubren;
- tiene en `usuario_prioridad` la `prioridad_id` del ticket.

**Paso 2: si no hay técnicos, buscar directores.** Se repite el filtro con el rol `'DIRECTOR'`. Si tampoco hay candidatos, el ticket queda en `'EN_ESPERA'` sin técnico y se envía una notificación `TICKET_SIN_CANDIDATO` a los directores para que lo asignen a mano.

**Paso 3: puntuar por rendimiento.** Para cada candidato se toman los tickets que ya resolvió, preferentemente de la misma categoría y prioridad y de los últimos 90 días:

- **FRT (First Response Time) del técnico** = promedio de (`ticket.fecha_respuesta` − fecha de aprobación de su asignación).
- **MTTR (Mean Time To Resolve) del técnico** = promedio de (`ticket.fecha_resuelto` − fecha de aprobación de su asignación − tiempo en `'ESPERANDO_POR_CLIENTE'`).

Las dos métricas se miden desde la asignación y no desde la creación del ticket, para no penalizar al técnico por el tiempo que el ticket esperó antes de llegarle. El tiempo de espera del cliente se calcula con `ticket_historial` (sección 7.4).

```
puntaje = 0.3 · (FRT_técnico  / FRT_promedio_equipo)
        + 0.4 · (MTTR_técnico / prioridad.sla_horas_resolucion)
        + 0.3 · (tickets abiertos actuales del técnico)
```

- Gana el **menor puntaje**.
- La carga actual evita que el técnico más rápido reciba todos los tickets.
- Un técnico **sin historial** toma el FRT y el MTTR promedio del equipo.
- Los pesos se pueden ajustar.

**Paso 4: registrar.**

1. Se crea una `asignacion` con `tipo_origen = 'AUTOMATICA'`, `estado = 'APROBADA'` y el puntaje en `motivo_solicitud`.
2. Se crea una fila en `usuario_asignacion` con el elegido como `'TECNICO_ASIGNADO'`.
3. Se actualiza `ticket.tecnico_asignado_id` y el ticket pasa a `'CLIENTE_ESPERANDO_RESPUESTA'`.
4. Se registra en `ticket_historial` (evento `ASIGNACION`) y se envía la notificación `TICKET_ASIGNADO` al técnico.

---

## 6. Mensajes del ticket

### 6.1 Canales

- **RN-17.** El **cliente responde únicamente por correo** y soporte responde únicamente desde la plataforma web. Por eso solo existen dos combinaciones válidas:

| tipo_emisor | canal_origen | Quién | usuario_id |
|---|---|---|---|
| `'SOPORTE'` | `'WEB'` | Técnico o director | Obligatorio |
| `'CLIENTE'` | `'EMAIL'` | Solicitante o un tercero que responde en el hilo | El del solicitante si coincide el correo; NULL si es un tercero |

Restricción sugerida en la base de datos:

```sql
CHECK ((tipo_emisor = 'SOPORTE' AND canal_origen = 'WEB')
    OR (tipo_emisor = 'CLIENTE' AND canal_origen = 'EMAIL'))
```

### 6.2 Respuesta de soporte (web)

1. Se guarda un `ticket_mensaje` con `tipo_emisor = 'SOPORTE'`, `canal_origen = 'WEB'`, `usuario_id`, `remitente_correo`, `remitente_nombre` y `cuerpo_mensaje`.
2. Se envía por correo dentro del mismo hilo, usando la cabecera `In-Reply-To` con `ticket.correo_hilo`.
3. Si `ticket.fecha_respuesta` es NULL, se llena en ese momento. Esa fecha es la que mide el **FRT**.
4. Si el ticket estaba en `'CLIENTE_ESPERANDO_RESPUESTA'`, pasa a `'ESPERANDO_POR_CLIENTE'`.

### 6.3 Respuesta del cliente (correo entrante)

1. El parser identifica el ticket por el `codigo` del asunto o por `In-Reply-To`/`References` comparados con `correo_hilo`.
2. Para no procesar dos veces el mismo correo, el parser lee solo los correos **no leídos** del buzón de soporte y los marca como leídos al terminar de guardarlos. Este control se hace en el buzón (IMAP), no en la base de datos.
3. Guarda el `ticket_mensaje` con `tipo_emisor = 'CLIENTE'` y `canal_origen = 'EMAIL'`. El cuerpo se limpia: se quita el historial citado y se sanitiza el HTML.
4. Busca el usuario por `remitente_correo`. Si no lo encuentra, `usuario_id` queda NULL.
5. Los archivos del correo se guardan en `ticket_adjuntos`.
6. El cambio de estado depende del estado actual:

| Estado actual | Nuevo estado |
|---|---|
| `'ESPERANDO_POR_CLIENTE'` | `'CLIENTE_ESPERANDO_RESPUESTA'` |
| `'CLIENTE_ESPERANDO_RESPUESTA'` / `'EN_ESPERA'` | Sin cambio |
| `'RESUELTO'` | `'CLIENTE_ESPERANDO_RESPUESTA'` (reapertura) |
| `'CERRADO'` | Sin cambio. Se responde automáticamente que el ticket está cerrado y que debe abrir una consulta nueva desde el bot. |

### 6.4 Adjuntos

- **RN-18.** Cada adjunto pertenece a un `ticket_mensaje`.
- **RN-19.** El archivo se guarda con un `nombre_almacenado` único (UUID) en `ruta_almacenado`. En la interfaz se muestra `nombre_original`.

---

## 7. Estados e historial del ticket

### 7.1 Estados

Los estados indican **de quién es el turno**.

| Estado | Significado | ¿Corre el SLA? |
|---|---|---|
| `'EN_ESPERA'` | Creado y todavía sin técnico. | Sí |
| `'CLIENTE_ESPERANDO_RESPUESTA'` | Le toca responder a soporte. | Sí |
| `'ESPERANDO_POR_CLIENTE'` | Le toca responder al cliente. | **No (pausa)** |
| `'RESUELTO'` | El técnico lo marcó como solucionado. | Se detiene |
| `'CERRADO'` | Cerrado de forma definitiva. | — |

### 7.2 Transiciones permitidas

| Desde | Hacia | Disparador | Campo que se llena |
|---|---|---|---|
| (nuevo) | `'EN_ESPERA'` | El bot escala el caso | `fecha_creacion` |
| `'EN_ESPERA'` | `'CLIENTE_ESPERANDO_RESPUESTA'` | Asignación aprobada | — |
| `'CLIENTE_ESPERANDO_RESPUESTA'` | `'ESPERANDO_POR_CLIENTE'` | Soporte responde | `fecha_respuesta` (solo la primera vez) |
| `'ESPERANDO_POR_CLIENTE'` | `'CLIENTE_ESPERANDO_RESPUESTA'` | El cliente responde por correo | — |
| `'CLIENTE_ESPERANDO_RESPUESTA'` / `'ESPERANDO_POR_CLIENTE'` | `'RESUELTO'` | El técnico asignado lo marca como resuelto | `fecha_resuelto` |
| `'RESUELTO'` | `'CLIENTE_ESPERANDO_RESPUESTA'` | El cliente responde (reapertura) | Se limpia `fecha_resuelto` |
| `'RESUELTO'` | `'CERRADO'` | Pasan X días sin respuesta (configurable, sugerido 3) | `fecha_cierre` |
| Cualquiera menos `'CERRADO'` | `'CERRADO'` | Un director lo cierra (duplicado, spam o fuera de alcance) | `fecha_cierre` |

- **RN-20.** Cualquier otra transición se rechaza.
- **RN-21.** `'CERRADO'` es un estado final y no se reabre.
- **RN-22.** Todo cambio de estado actualiza `ticket.fecha_actualizacion` y genera una fila en `ticket_historial`.

### 7.3 `ticket_historial`

Registra **los eventos importantes** del ticket, incluidos todos sus cambios de estado. Es un log: sus filas se insertan y nunca se modifican.

| Campo | Uso |
|---|---|
| `id` | Identificador del evento. |
| `ticket_id` | Ticket afectado. La relación es ticket 1 → 0..\* historial. |
| `usuario_id` *(propuesto)* | Quién provocó el evento. Es NULL si fue el sistema (el bot, el cierre automático o el parser). |
| `tipo_evento` | Código del evento (tabla de abajo). Cada código implica un estado resultante fijo, así que no hace falta guardar el estado aparte. |
| `mensaje` | Detalle legible del evento, por ejemplo "Asignado a Ana Pérez (puntaje 0.82)". |
| `fecha_creacion` | Momento del evento. Es la base para calcular tiempos. |

> Se recomienda quitar `fecha_actualizacion` de esta tabla, porque un log no se modifica.

**Eventos**

| tipo_evento | ¿Cambia el estado? | Estado del ticket después del evento | Ejemplo de `mensaje` |
|---|---|---|---|
| `CREACION` | Sí | `'EN_ESPERA'` | Ticket creado desde el bot. |
| `ASIGNACION` | Sí | `'CLIENTE_ESPERANDO_RESPUESTA'` | Asignado a Ana Pérez (automática, puntaje 0.82). |
| `REASIGNACION` | No | Se mantiene | Reasignado de Ana Pérez a Luis Rojas. |
| `SOLICITUD_ASIGNACION` | No | Se mantiene | Luis Rojas solicitó tomar el ticket. |
| `SOLICITUD_RECHAZADA` | No | Se mantiene | Solicitud de Luis Rojas rechazada por el director. |
| `RESPUESTA_SOPORTE` | Sí | `'ESPERANDO_POR_CLIENTE'` | Soporte respondió al cliente. |
| `RESPUESTA_CLIENTE` | Sí | `'CLIENTE_ESPERANDO_RESPUESTA'` | El cliente respondió por correo. |
| `RESUELTO` | Sí | `'RESUELTO'` | Marcado como resuelto por Ana Pérez. |
| `REAPERTURA` | Sí | `'CLIENTE_ESPERANDO_RESPUESTA'` | Reabierto por respuesta del cliente. |
| `CIERRE_AUTOMATICO` | Sí | `'CERRADO'` | Cerrado tras 3 días sin respuesta. |
| `CIERRE_MANUAL` | Sí | `'CERRADO'` | Cerrado por el director: duplicado de TCK-098. |
| `SLA_POR_VENCER` / `SLA_VENCIDO` | No | Se mantiene | Quedan 2 h del SLA. |
| `CAMBIO_PRIORIDAD` / `CAMBIO_CATEGORIA` | No | Se mantiene | Prioridad cambiada de MEDIA a ALTA. |

- **RN-23.** Un mensaje que no cambia el estado (por ejemplo, un segundo mensaje seguido de soporte) **no** genera una fila de historial. El mensaje ya queda en `ticket_mensaje`. Por eso `RESPUESTA_SOPORTE` y `RESPUESTA_CLIENTE` solo se registran cuando cambian el estado.
- **RN-24.** Cada `tipo_evento` que cambia el estado corresponde siempre al mismo estado resultante (tabla de arriba). El evento se inserta en la misma transacción que actualiza `ticket.estado`, para que el historial y el ticket nunca se contradigan.
- **RN-25.** El estado del ticket en cualquier momento pasado se reconstruye con el último evento que cambia el estado, ordenando por `fecha_creacion`.
- **RN-26.** `mensaje` es solo descriptivo. Ningún cálculo depende de su texto; las métricas usan `tipo_evento` y `fecha_creacion`.

### 7.4 Métricas calculadas con el historial

- **FRT del ticket** = `fecha_respuesta` − `fecha_creacion`.
- **FRT del técnico** = `fecha_respuesta` − fecha del evento `ASIGNACION` (o `REASIGNACION`) que le corresponde.
- **Tiempo en pausa** = suma de los intervalos en que el ticket estuvo en `'ESPERANDO_POR_CLIENTE'`. Cada intervalo empieza en un evento `RESPUESTA_SOPORTE` y termina en el siguiente evento que cambia el estado (`RESPUESTA_CLIENTE`, `RESUELTO` o `CIERRE_MANUAL`).
- **MTTR** = (`fecha_resuelto` − fecha de asignación) − tiempo en pausa.
- **Cumplimiento del SLA** = MTTR ≤ `prioridad.sla_horas_resolucion`.

---

## 8. Notificaciones

| Tabla | Uso |
|---|---|
| `notificacion` | El evento, que se crea una sola vez: `tipo`, `titulo`, `mensaje`, `datos` (JSON con el código del ticket, la prioridad, etc.) y `ticket_id` *(relación propuesta, puede ser NULL)*. |
| `notificacion_destinatario` | Una fila por cada usuario que recibe la notificación, con su propio `leida` y `fecha_leida`. |

**Tipos sugeridos**

| tipo | Destinatarios |
|---|---|
| `TICKET_NUEVO` | Directores |
| `TICKET_SIN_CANDIDATO` | Directores |
| `TICKET_ASIGNADO` | El técnico asignado |
| `SOLICITUD_ASIGNACION` | Directores |
| `SOLICITUD_RESUELTA` | El técnico solicitante |
| `RESPUESTA_CLIENTE` | El técnico asignado |
| `TICKET_REABIERTO` | El técnico asignado |
| `SLA_POR_VENCER` / `SLA_VENCIDO` | El técnico asignado y los directores |

- **RN-27.** Las notificaciones son solo para usuarios internos. Al cliente se le avisa por correo.

---

## 9. Flujo completo (resumen)

```
Usuario abre el widget en Moodle
  └─ interaccion_bot (estado = 'NO_RESUELTO')
       └─ interaccion_mensaje (orden 1..n, origen 'USUARIO' | 'BOT')
            ├─ Resuelto → estado = 'RESUELTO' (fin)
            ├─ Abandono → queda en 'NO_RESUELTO' (fin)
            └─ Escalado → estado = 'ESCALADO' + ticket ('EN_ESPERA') + ticket_categoria
                   ├─ ticket_historial: CREACION
                   ├─ Correo inicial al cliente (correo_hilo)
                   └─ Asignación automática
                        (filtro por categoría y prioridad → técnico o director → puntaje FRT/MTTR/carga)
                        ├─ asignacion ('AUTOMATICA', 'APROBADA') + usuario_asignacion
                        └─ ticket → 'CLIENTE_ESPERANDO_RESPUESTA' + notificación
                              ↕ ticket_mensaje: SOPORTE/WEB ⇄ CLIENTE/EMAIL
                              ↕ 'CLIENTE_ESPERANDO_RESPUESTA' ⇄ 'ESPERANDO_POR_CLIENTE'
                              └─ 'RESUELTO' → (X días) → 'CERRADO'
```

---

## 10. Cambios pendientes en el modelo para soportar esta lógica

1. Agregar la relación `ticket` → `interaccion_bot` (0..1). En el Excel aparece como `conversacion_id`, que conviene renombrar a `interaccion_bot_id`.
2. Agregar `usuario_id` (nullable) en `interaccion_bot` y corregir la cardinalidad: usuario 0..1 → interaccion 0..\*. Reemplazar `es_resuelto` por `estado` en el diagrama y en el Excel.
3. Corregir la cardinalidad de `ticket_historial` (ticket 1 → 0..\*). Agregar `usuario_id` y quitar `fecha_actualizacion`. En el Excel, reemplazar `estado_anterior`, `estado_nuevo` y `comentario` por `tipo_evento` y `mensaje`.
4. Agregar el valor `'AUTOMATICA'` a `asignacion.tipo_origen`.
5. Agregar la relación `notificacion` → `ticket` (0..1) y corregir el nombre `notifiacion_destinaratio` → `notificacion_destinatario`.
6. Restricciones: UNIQUE en (`interaccion_bot_id`, `orden`), en `usuario.ci` y en `usuario.correo`; CHECK de `interaccion_mensaje.origen`, `interaccion_bot.estado`, `ticket.estado`, `tipo_emisor` + `canal_origen`, y de los valores de `asignacion` y `usuario_asignacion`.
7. Unificar los nombres entre el diagrama y el Excel (`remitente_correo`/`remitente_email`). Quitar `correo_mensaje_id` también del Excel.
8. **Decisión pendiente del equipo:** si un ticket tiene varias categorías, ¿el técnico debe cubrirlas todas o basta con la principal? En el segundo caso, agregar `ticket_categoria.es_principal`.
