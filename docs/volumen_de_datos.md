# Volumen de datos

## rol

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| codigo | VARCHAR | 20 | PK | No | Identificador del rol: código de negocio para reglas internas. |  |
| nombre | VARCHAR | 50 | - | No | Nombre del rol: 'DIRECTOR', 'TECNICO', 'DOCENTE', 'ESTUDIANTE', 'VISITANTE'. | UNIQUE |
| descripcion | TEXT | Variable | - | No | Detalle sobre el alcance funcional del rol en la institución. |  |
| es_interno | BOOLEAN | 1 byte | - | No | TRUE para personal de la plataforma (DIRECTOR, TECNICO); FALSE para usuarios externos (DOCENTE, ESTUDIANTE, VISITANTE). |  |
| fecha_creacion | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora de inserción del registro. | DEFAULT now() |
| fecha_actualizacion | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora de la última modificación del registro. | DEFAULT now() |

## usuario

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| rol_codigo | VARCHAR | 20 | FK | No | Referencia al rol asignado (rol.codigo). Determina si es interno o externo. |  |
| ci | VARCHAR | 20 | PK | No | Carnet de identidad. Identificador del usuario. |  |
| nombre | VARCHAR | 100 | - | No | Nombre o nombres del usuario. |  |
| apellido | VARCHAR | 100 | - | Sí | Apellidos del usuario (puede ser nulo en visitantes). |  |
| correo | VARCHAR | 150 | - | No | Correo único para notificaciones y para el hilo de correo de los tickets. Identificador único junto con el CI. | UNIQUE |
| contrasenia | VARCHAR | 255 | - | Sí | Hash de la contraseña. Obligatorio para internos (DIRECTOR, TECNICO); nulo para externos. |  |
| sesion | BOOLEAN | 1 byte | - | No | TRUE solo para DIRECTOR y TECNICO, que inician sesión en la plataforma; FALSE para los demás. | DEFAULT FALSE |
| activo | BOOLEAN | 1 byte | - | No | Estado lógico del usuario. Se desactiva en lugar de eliminarse para no romper la integridad referencial. | DEFAULT TRUE |
| fecha_creacion | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora de registro del usuario (manual o automático desde el bot). | DEFAULT now() |
| fecha_actualizacion | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora de la última actualización de datos. | DEFAULT now() |

## categoria

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| id | SERIAL (INT4) | 4 bytes | PK | No | Identificador numérico de la categoría de soporte. |  |
| nombre | VARCHAR | 100 | - | No | Nombre descriptivo de la temática. | UNIQUE |
| descripcion | TEXT | Variable | - | Sí | Tipo de problemas que abarca. Guía la asignación y sirve de contexto al bot. |  |
| activo | BOOLEAN | 1 byte | - | No | Permite archivar categorías sin perder el historial de tickets antiguos. | DEFAULT TRUE |
| fecha_creacion | TIMESTAMPTZ | 8 bytes | - | No | Marca temporal de creación. | DEFAULT now() |
| fecha_actualizacion | TIMESTAMPTZ | 8 bytes | - | No | Marca temporal de última modificación. | DEFAULT now() |

## prioridad

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| codigo | VARCHAR | 20 | PK | No | Identificador de la prioridad: código de negocio para reglas internas. |  |
| nombre | VARCHAR | 50 | - | No | Etiqueta visual de la prioridad. |  |
| peso_nivel | INT | 4 bytes | - | No | Valor ordinal (1, 2, 3…) para ordenar la cola de atención por severidad. | UNIQUE |
| sla_horas_resolucion | INT | 4 bytes | - | No | Tiempo máximo de resolución comprometido, en horas. Referencia para el MTTR y para el puntaje de asignación. | CHECK > 0 |
| activo | BOOLEAN | 1 byte | - | No | Define si la prioridad está disponible para tickets nuevos. | DEFAULT TRUE |
| fecha_creacion | TIMESTAMPTZ | 8 bytes | - | No | Marca temporal de creación. | DEFAULT now() |
| fecha_actualizacion | TIMESTAMPTZ | 8 bytes | - | No | Marca temporal de última modificación. | DEFAULT now() |

## usuario_categoria

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| usuario_ci | VARCHAR | 20 | PK, FK | No | Técnico o director capacitado (usuario.ci). |  |
| categoria_id | INT | 4 bytes | PK, FK | No | Categoría que el usuario puede atender (categoria.id). |  |
| asignado_en | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora en que se le asignó la categoría. | DEFAULT now() |

## usuario_prioridad

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| usuario_ci | VARCHAR | 20 | PK, FK | No | Técnico o director capacitado (usuario.ci). |  |
| prioridad_codigo | VARCHAR | 20 | PK, FK | No | Nivel de prioridad que el usuario puede atender (prioridad.codigo). |  |
| asignado_en | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora en que se le asignó la prioridad. | DEFAULT now() |

## faq

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| id | SERIAL (INT4) | 4 bytes | PK | No | Identificador único de la pregunta frecuente. |  |
| usuario_ci | VARCHAR | 20 | FK | No | Usuario interno que redactó la FAQ (usuario.ci). |  |
| pregunta | VARCHAR | 255 | - | No | Pregunta frecuente. |  |
| respuesta | TEXT | Variable | - | No | Respuesta que usa el bot. |  |
| activo | BOOLEAN | 1 byte | - | No | El bot solo consulta las FAQ activas. | DEFAULT TRUE |
| fecha_creacion | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora de creación. | DEFAULT now() |
| fecha_actualizacion | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora de la última modificación. | DEFAULT now() |

## interaccion_bot

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| id | SERIAL (INT4) | 4 bytes | PK | No | Identificador único de la conversación con el bot. |  |
| usuario_ci | VARCHAR | 20 | FK | Sí | Usuario que conversa (usuario.ci). Nulo para un visitante anónimo hasta que se identifica al escalar. |  |
| estado | VARCHAR | 20 | - | No | Resultado de la conversación: 'NO_RESUELTO' (inicial o abandonada), 'RESUELTO' (el bot resolvió) o 'ESCALADO' (se creó un ticket). | CHECK IN ('NO_RESUELTO','RESUELTO','ESCALADO') · DEFAULT 'NO_RESUELTO' |
| fecha_creacion | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora en que se abrió el widget. | DEFAULT now() |

## interaccion_mensaje

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| id | SERIAL (INT4) | 4 bytes | PK | No | Identificador único del mensaje. |  |
| interaccion_bot_id | INT | 4 bytes | FK | No | Conversación a la que pertenece el mensaje (interaccion_bot.id). |  |
| orden | INT | 4 bytes | - | No | Número correlativo dentro de la conversación: empieza en 1 y sube de uno en uno hasta n. Lo asigna el backend. | UNIQUE (interaccion_bot_id, orden) · CHECK >= 1 |
| origen | VARCHAR | 10 | - | No | Indica únicamente quién envió el mensaje: 'USUARIO' o 'BOT'. | CHECK IN ('USUARIO','BOT') |
| contenido | TEXT | Variable | - | No | Texto del mensaje. |  |
| fecha_creacion | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora del mensaje. | DEFAULT now() |

## ticket

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| codigo | VARCHAR | 20 | PK | No | Identificador del ticket: código visible autogenerado (ej. TCK-105). Va en el asunto del correo para identificar el ticket al parsear. |  |
| solicitante_ci | VARCHAR | 20 | FK | No | Usuario externo que levantó el ticket desde el bot (usuario.ci). |  |
| tecnico_asignado_ci | VARCHAR | 20 | FK | Sí | Técnico o director que atiende el ticket (usuario.ci). Solo lo cambia una asignación APROBADA. Nulo mientras no haya asignación. |  |
| prioridad_codigo | VARCHAR | 20 | FK | No | Nivel de prioridad del ticket (prioridad.codigo). |  |
| asunto | VARCHAR | 200 | - | No | Título resumido del incidente. También es el asunto del hilo de correo. |  |
| descripcion | TEXT | Variable | - | No | Problema consolidado por el bot al escalar el caso. |  |
| estado | VARCHAR | 40 | - | No | 'EN_ESPERA' (sin técnico), 'CLIENTE_ESPERANDO_RESPUESTA' (turno de soporte), 'ESPERANDO_POR_CLIENTE' (turno del cliente, SLA en pausa), 'RESUELTO', 'CERRADO'. | CHECK IN (…) · DEFAULT 'EN_ESPERA' |
| correo_hilo | VARCHAR | 255 | - | Sí | Message-ID del primer correo enviado. Sirve para encadenar las respuestas en el mismo hilo. |  |
| fecha_creacion | TIMESTAMPTZ | 8 bytes | - | No | Apertura del ticket (t₀ del SLA). | DEFAULT now() |
| fecha_respuesta | TIMESTAMPTZ | 8 bytes | - | Sí | Primera respuesta de soporte. FRT = fecha_respuesta − fecha_creacion. |  |
| fecha_resuelto | TIMESTAMPTZ | 8 bytes | - | Sí | Paso a 'RESUELTO'. Se limpia si el ticket se reabre. Base del MTTR. |  |
| fecha_cierre | TIMESTAMPTZ | 8 bytes | - | Sí | Paso a 'CERRADO' (automático o manual). |  |
| fecha_actualizacion | TIMESTAMPTZ | 8 bytes | - | No | Último cambio de estado o actualización. | DEFAULT now() |

## ticket_categoria

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| ticket_codigo | VARCHAR | 20 | PK, FK | No | Ticket clasificado (ticket.codigo). |  |
| categoria_id | INT | 4 bytes | PK, FK | No | Categoría asociada al problema (categoria.id). Un ticket tiene 1 o N categorías. |  |

## ticket_historial

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| id | SERIAL (INT4) | 4 bytes | PK | No | Identificador del evento del historial. |  |
| ticket_codigo | VARCHAR | 20 | FK | No | Ticket afectado (ticket.codigo). |  |
| tipo_evento | VARCHAR | 40 | - | No | Se reconoce el tipo de evento que se realizara el ticket para guardar el historial del mismo. | CHECK IN (…) |
| mensaje | TEXT | Variable | - | Sí | Detalle legible del evento (ej. 'Asignado a Ana Pérez, puntaje 0.82'). |  |
| fecha_creacion | TIMESTAMPTZ | 8 bytes | - | No | Momento del evento. Se usa para calcular FRT, MTTR y el tiempo en pausa. | DEFAULT now() |
| fecha_actualizacion | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora de la última modificación del registro. | DEFAULT now() |

## ticket_mensaje

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| id | SERIAL (INT4) | 4 bytes | PK | No | Identificador único del mensaje del hilo. |  |
| ticket_codigo | VARCHAR | 20 | FK | No | Ticket al que pertenece el mensaje (ticket.codigo). |  |
| usuario_ci | VARCHAR | 20 | FK | Sí | Emisor registrado (usuario.ci). Obligatorio para SOPORTE; para CLIENTE se llena si el remitente coincide con un usuario, si no queda nulo. |  |
| tipo_emisor | VARCHAR | 20 | - | No | 'SOPORTE' (técnico o director) o 'CLIENTE' (solicitante o tercero en el hilo). | CHECK con canal_origen |
| canal_origen | VARCHAR | 20 | - | No | 'WEB' (soporte responde desde la plataforma) o 'EMAIL' (el cliente responde solo por correo). | CHECK ((SOPORTE, WEB) o (CLIENTE, EMAIL)) |
| remitente_correo | VARCHAR | 150 | - | No | Correo de quien envía el mensaje. Permite saber quién respondió aunque usuario_id sea nulo. |  |
| remitente_nombre | VARCHAR | 150 | - | Sí | Nombre visible del remitente (sesión web o cabecera From: del correo). |  |
| cuerpo_mensaje | TEXT | Variable | - | No | Contenido limpio del mensaje, sin el historial citado del correo. |  |
| fecha_creacion | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora en que se registró el mensaje. | DEFAULT now() |

## ticket_adjuntos

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| id | SERIAL (INT4) | 4 bytes | PK | No | Identificador único del archivo adjunto. |  |
| ticket_mensaje_id | INT | 4 bytes | FK | No | Mensaje del hilo al que pertenece el archivo (ticket_mensaje.id). |  |
| nombre_original | VARCHAR | 255 | - | No | Nombre con el que se subió el archivo. Es el que se muestra en la interfaz. |  |
| extension | VARCHAR | 20 | - | No | Extensión del archivo (pdf, png, jpg, docx). |  |
| nombre_almacenado | VARCHAR | 255 | - | No | Nombre único (UUID) con el que el backend guarda el archivo. | UNIQUE |
| ruta_almacenado | TEXT | Variable | - | No | Ruta relativa o URL donde está guardado el archivo. |  |
| fecha_creacion | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora en que se registró el archivo. | DEFAULT now() |

## notificacion

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| id | SERIAL (INT4) | 4 bytes | PK | No | Identificador único de la notificación (evento). |  |
| tipo | VARCHAR | 60 | - | No | Se define el tipo de notifiacion como ACTUALIZACION_TICKET, CAMBIO_ESTADO_TICKET, etc, todo lo que sea una alerta para verficar los tickets dentro de la plataforma | CHECK IN (…) |
| titulo | VARCHAR | 200 | - | No | Título breve que se muestra en la lista de avisos. |  |
| mensaje | TEXT | Variable | - | No | Contenido detallado del aviso. |  |
| datos | JSONB | Variable | - | Sí | Metadatos del evento (código del ticket, prioridad, horas de inactividad, etc.). |  |
| fecha_creacion | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora de generación del evento. | DEFAULT now() |

## notificacion_destinatario

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| notificacion_id | INT | 4 bytes | PK, FK | No | Notificación recibida (notificacion.id). |  |
| usuario_ci | VARCHAR | 20 | PK, FK | No | Usuario interno que la recibe (usuario.ci). |  |
| leida | BOOLEAN | 1 byte | - | No | FALSE = no leída (activa el indicador), TRUE = leída. Cada destinatario tiene su propio valor. | DEFAULT FALSE |
| fecha_leida | TIMESTAMPTZ | 8 bytes | - | Sí | Fecha y hora en que el usuario abrió o marcó la notificación. |  |

## asignacion

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| id | SERIAL (INT4) | 4 bytes | PK | No | Identificador único del trámite de asignación. |  |
| ticket_codigo | VARCHAR | 20 | FK | No | Ticket del trámite (ticket.codigo). |  |
| estado | VARCHAR | 20 | - | No | 'PENDIENTE', 'APROBADA' o 'RECHAZADA'. Solo una APROBADA cambia ticket.tecnico_asignado_ci. Un ticket tiene como máximo una PENDIENTE. | CHECK IN (…) |
| tipo_origen | VARCHAR | 30 | - | No | 'AUTOMATICA' (algoritmo por capacidad y FRT/MTTR/carga), 'ASIGNACION_DIRECTA' (director) o 'SOLICITUD_TECNICO' (técnico pide tomar o derivar). | CHECK IN (…) |
| motivo_solicitud | TEXT | Variable | - | Sí | Justificación al iniciar el trámite. En una asignación automática guarda el puntaje, el FRT y el MTTR del elegido. |  |
| motivo_resolucion | TEXT | Variable | - | Sí | Observación del director al aprobar o rechazar. Obligatoria si es RECHAZADA. |  |
| fecha_creacion | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora en que se registró el trámite. | DEFAULT now() |
| fecha_actualizacion | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora del último cambio de estado (aprobación o rechazo). | DEFAULT now() |

## usuario_asignacion

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción | Restricción |
|---|---|---|---|---|---|---|
| asignacion_id | INT | 4 bytes | PK, FK | No | Trámite al que pertenece (asignacion.id). |  |
| usuario_ci | VARCHAR | 20 | PK, FK | No | Usuario que participa (usuario.ci). |  |
| rol_participacion | VARCHAR | 30 | - | No | 'SOLICITANTE', 'TECNICO_ASIGNADO' o 'APROBADOR'. | CHECK IN (…) |
| fecha_accion | TIMESTAMPTZ | 8 bytes | - | No | Fecha y hora en que el usuario intervino en el trámite. | DEFAULT now() |
