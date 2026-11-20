# Análisis de Estructura de la Base de Datos (`DATABASE-ANALISIS.md`)

Este documento desglosa la estructura completa de la base de datos definida en la carpeta `docs/design database` a partir de los archivos **[Diagrama Conceptual.jpg](file:///C:/Users/Erick/Documents/Universidad/tecno/Proyecto%20correo/tecnoweb-correo/docs/design%20database/Diagrama%20Conceptual.jpg)** y **[Volumen de datos.xlsx](file:///C:/Users/Erick/Documents/Universidad/tecno/Proyecto%20correo/tecnoweb-correo/docs/design%20database/Volumen%20de%20datos.xlsx)**.

---

## 1. Visión Estructural del Esquema

La base de datos está compuesta por **16 tablas** relacionales orientadas a la gestión de **Tickets de Soporte / Mesa de Ayuda multicanal (Correo, Bot y Web) integrada con Moodle**, organizadas en cuatro grupos estructurales:

1. **Tablas Maestras y de Catálogo (4 tablas):**
   - `rol`: Define los perfiles del sistema y la frontera entre personal interno de plataforma y solicitantes externos.
   - `usuario`: Almacena tanto a los operadores internos (`DIRECTOR`, `TECNICO`) como a los solicitantes (`DOCENTE`, `ESTUDIANTE`, `VISITANTE`).
   - `categoria`: Catálogo de temáticas de problemas para clasificación y enrutamiento.
   - `prioridad`: Niveles de severidad, pesos ordinales de atención y acuerdos de nivel de servicio (`sla_horas_resolucion`).
2. **Tablas Asociativas de Competencias del Técnico (2 tablas N:M):**
   - `usuario_categoria`: Qué categorías de soporte está autorizado a resolver cada técnico.
   - `usuario_prioridad`: Qué niveles de prioridad tiene habilitados para atender cada técnico.
3. **Tablas Transaccionales de Tickets y Mensajería (4 tablas):**
   - `ticket`: Cabecera del incidente, vínculo a la conversación origen (`conversacion_id`), estado del flujo, métricas de tiempo (`FRT` y `MTTR`) y trazabilidad del hilo de correo (`correo_hilo`).
   - `ticket_categoria`: Tabla intermedia (N:M) que asocia 1 o N categorías a un ticket.
   - `ticket_mensaje`: Historial cronológico de respuestas dentro de la conversación del ticket (`SOPORTE` vs `CLIENTE`, vía `WEB` o `EMAIL`).
   - `ticket_adjuntos`: Archivos adjuntos asociados a cada mensaje individual del hilo.
4. **Tablas de Bot/Conversación, FAQ, Notificaciones y Asignaciones (6 tablas):**
   - `conversacion`: Sesión o hilo conversacional previo a la apertura de un ticket.
   - `mensaje`: Mensajes secuenciales intercambiados dentro de una `conversacion`.
   - `faq`: Preguntas frecuentes y respuestas rápidas creadas por usuarios del sistema.
   - `notificaciones`: Alertas internas en plataforma dirigidas a los usuarios (vinculadas opcionalmente a un `ticket`).
   - `asignacion`: Cabecera de trámites de asignación o solicitudes de cambio de técnico sobre un ticket (`SOLICITUD_TECNICO` o `ASIGNACION_DIRECTA`) con flujo de aprobación/rechazo.
   - `usuario_asignacion`: Participantes involucrados en cada trámite de asignación según su rol (`SOLICITANTE`, `TECNICO_ASIGNADO`, `APROBADOR`) y marca temporal de acción.

---

## 2. Diagrama Entidad-Relación y Cardinalidades

A continuación se representa la estructura completa de tablas, llaves y relaciones según el **Diagrama Conceptual** y el diccionario de **Volumen de Datos**:

```mermaid
erDiagram
    ROL ||--o{ USUARIO : "asigna (1 a 0..*)"
    USUARIO ||--o{ USUARIO_CATEGORIA : "tiene competencia (0..* a 1..*)"
    CATEGORIA ||--o{ USUARIO_CATEGORIA : "asignada a"
    USUARIO ||--o{ USUARIO_PRIORIDAD : "habilitado en (0..* a 0..*)"
    PRIORIDAD ||--o{ USUARIO_PRIORIDAD : "asignada a"

    PRIORIDAD ||--o{ TICKET : "prioriza (1 a 0..*)"
    USUARIO ||--o{ TICKET : "apertura / solicitante_id (1 a 0..*)"
    USUARIO |o--o{ TICKET : "atiende / tecnico_asignado_id (1 a 0..*)"

    TICKET ||--|{ TICKET_CATEGORIA : "clasificado en (0..* a 1..*)"
    CATEGORIA ||--o{ TICKET_CATEGORIA : "agrupa"

    TICKET ||--|{ TICKET_MENSAJE : "pertenece (1 a 1..*)"
    USUARIO |o--o{ TICKET_MENSAJE : "emite (0..1 a 0..*)"
    TICKET_MENSAJE ||--o{ TICKET_ADJUNTOS : "pertenece (1 a 0..*)"

    CONVERSACION ||--|{ MENSAJE : "contiene (1 a 1..*)"
    CONVERSACION ||--o| TICKET : "origina (1 a 0..1)"
    USUARIO ||--o{ FAQ : "crea (1 a 0..*)"
    USUARIO ||--o{ NOTIFICACIONES : "recibe (1 a 0..*)"
    TICKET |o--o{ NOTIFICACIONES : "genera (0..1 a 0..*)"
    TICKET ||--o{ ASIGNACION : "registra tramite (1 a 0..*)"
    ASIGNACION ||--|{ USUARIO_ASIGNACION : "involucra (1 a 1..*)"
    USUARIO ||--o{ USUARIO_ASIGNACION : "participa (1 a 0..*)"

    ROL {
        SERIAL id PK "4 bytes"
        VARCHAR(50) nombre UK "NOT NULL"
        TEXT descripcion "NOT NULL"
        BOOLEAN es_interno "1 byte, NOT NULL"
        TIMESTAMPTZ fecha_creacion "8 bytes, NOT NULL"
        TIMESTAMPTZ fecha_actualizacion "8 bytes, NOT NULL"
    }

    USUARIO {
        SERIAL id PK "4 bytes"
        INT rol_id FK "4 bytes, NOT NULL"
        VARCHAR(100) nombre "NOT NULL"
        VARCHAR(100) apellido "NULL"
        VARCHAR(150) correo UK "NOT NULL"
        VARCHAR(255) contrasenia "NULL"
        BOOLEAN sesion "1 byte, NOT NULL"
        INT moodle_user_id "4 bytes, NULL"
        BOOLEAN activo "1 byte, NOT NULL"
        TIMESTAMPTZ fecha_creacion "8 bytes, NOT NULL"
        TIMESTAMPTZ fecha_actualizacion "8 bytes, NOT NULL"
    }

    CATEGORIA {
        SERIAL id PK "4 bytes"
        VARCHAR(100) nombre "NOT NULL"
        TEXT descripcion "NULL"
        BOOLEAN activo "1 byte, NOT NULL"
        TIMESTAMPTZ fecha_creacion "8 bytes, NOT NULL"
        TIMESTAMPTZ fecha_actualizacion "8 bytes, NOT NULL"
    }

    PRIORIDAD {
        SERIAL id PK "4 bytes"
        VARCHAR(50) nombre "NOT NULL"
        VARCHAR(20) codigo UK "NOT NULL"
        INT peso_nivel "4 bytes, NOT NULL"
        INT sla_horas_resolucion "4 bytes, NOT NULL"
        BOOLEAN activo "1 byte, NOT NULL"
        TIMESTAMPTZ fecha_creacion "8 bytes, NOT NULL"
        TIMESTAMPTZ fecha_actualizacion "8 bytes, NOT NULL"
    }

    USUARIO_CATEGORIA {
        INT usuario_id PK, FK "4 bytes, NOT NULL"
        INT categoria_id PK, FK "4 bytes, NOT NULL"
    }

    USUARIO_PRIORIDAD {
        INT usuario_id PK, FK "4 bytes, NOT NULL"
        INT prioridad_id PK, FK "4 bytes, NOT NULL"
    }

    TICKET {
        SERIAL id PK "4 bytes"
        VARCHAR(20) codigo UK "NOT NULL"
        INT conversacion_id UK, FK "4 bytes, NOT NULL"
        INT solicitante_id FK "4 bytes, NOT NULL"
        INT tecnico_asignado_id FK "4 bytes, NULL"
        INT prioridad_id FK "4 bytes, NOT NULL"
        VARCHAR(200) asunto "NOT NULL"
        TEXT descripcion "NOT NULL"
        VARCHAR(40) estado "NOT NULL"
        VARCHAR(255) correo_hilo "NULL"
        TIMESTAMPTZ fecha_creacion "8 bytes, NOT NULL"
        TIMESTAMPTZ fecha_respuesta "8 bytes, NULL"
        TIMESTAMPTZ fecha_resuelto "8 bytes, NULL"
        TIMESTAMPTZ fecha_cierre "8 bytes, NULL"
        TIMESTAMPTZ fecha_actualizacion "8 bytes, NOT NULL"
    }

    TICKET_CATEGORIA {
        INT ticket_id PK, FK "4 bytes, NOT NULL"
        INT categoria_id PK, FK "4 bytes, NOT NULL"
    }

    TICKET_MENSAJE {
        SERIAL id PK "4 bytes"
        INT ticket_id FK "4 bytes, NOT NULL"
        INT usuario_id FK "4 bytes, NULL"
        VARCHAR(20) tipo_emisor "NOT NULL"
        VARCHAR(20) canal_origen "NOT NULL"
        VARCHAR(150) remitente_email "NOT NULL"
        VARCHAR(150) remitente_nombre "NULL"
        TEXT cuerpo_mensaje "NOT NULL"
        VARCHAR(255) correo_message_id "NULL"
        TIMESTAMPTZ fecha_creacion "8 bytes, NOT NULL"
    }

    TICKET_ADJUNTOS {
        SERIAL id PK "4 bytes"
        INT mensaje_id FK "4 bytes, NOT NULL"
        VARCHAR(255) nombre_original "NOT NULL"
        VARCHAR(20) extension "NOT NULL"
        VARCHAR(255) nombre_almacenado "NOT NULL"
        TEXT ruta_almacenado "NOT NULL"
        TIMESTAMPTZ fecha_creacion "8 bytes, NOT NULL"
    }

    CONVERSACION {
        SERIAL id PK "4 bytes"
        TIMESTAMPTZ fecha_creacion "8 bytes, NOT NULL"
    }

    MENSAJE {
        SERIAL id PK "4 bytes"
        INT conversacion_id FK "4 bytes, NOT NULL"
        INT orden "4 bytes, NOT NULL"
        VARCHAR(255) contenido "NOT NULL"
        VARCHAR(35) origen "NOT NULL"
        TIMESTAMPTZ fecha_creacion "8 bytes, NOT NULL"
    }

    FAQ {
        SERIAL id PK "4 bytes"
        INT usuario_id FK "4 bytes, NOT NULL"
        VARCHAR(255) pregunta "NOT NULL"
        VARCHAR(255) respuesta "NOT NULL"
        TIMESTAMPTZ fecha_creacion "8 bytes, NOT NULL"
    }

    NOTIFICACIONES {
        SERIAL id PK "4 bytes"
        BIGINT usuario_id FK "8 bytes, NOT NULL"
        VARCHAR(60) tipo "NOT NULL"
        VARCHAR(191) titulo "NOT NULL"
        TEXT mensaje "NOT NULL"
        BIGINT ticket_id FK "8 bytes, NULL"
        VARCHAR(255) datos "NULL"
        BOOLEAN leida "1 byte, NOT NULL"
        TIMESTAMPTZ fecha_leida "8 bytes, NULL"
        TIMESTAMPTZ fecha_creacion "8 bytes, NOT NULL"
        TIMESTAMPTZ fecha_actualizacion "8 bytes, NOT NULL"
    }

    ASIGNACION {
        SERIAL id PK "4 bytes"
        BIGINT ticket_id FK "8 bytes, NOT NULL"
        VARCHAR(20) estado "NOT NULL"
        VARCHAR(30) tipo_origen "NOT NULL"
        TEXT motivo_solicitud "NULL"
        TEXT motivo_resolucion "NULL"
        TIMESTAMPTZ fecha_creacion "8 bytes, NOT NULL"
        TIMESTAMPTZ fecha_resolucion "8 bytes, NULL"
    }

    USUARIO_ASIGNACION {
        SERIAL id PK "4 bytes"
        BIGINT asignacion_id FK "8 bytes, NOT NULL"
        BIGINT usuario_id FK "8 bytes, NOT NULL"
        VARCHAR(30) rol_participacion "NOT NULL"
        TIMESTAMPTZ fecha_accion "8 bytes, NOT NULL"
    }
```

---

## 3. Desglose Detallado por Tabla

### 3.1. Tabla `rol`
Define los perfiles de usuario dentro de la institución y establece qué roles pertenecen al personal interno de la plataforma frente a los usuarios provenientes de Moodle o externos.

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `id` | `SERIAL (INT4)` | 4 bytes | **PK** | No | Identificador numérico autoincremental del rol. |
| `nombre` | `VARCHAR` | 50 | **UNIQUE** | No | Nombre único del rol (`DIRECTOR`, `TECNICO`, `DOCENTE`, `ESTUDIANTE`, `VISITANTE`). |
| `descripcion` | `TEXT` | Variable | - | No | Detalle sobre el alcance funcional de dicho rol en la institución. |
| `es_interno` | `BOOLEAN` | 1 byte | - | No | Marca de frontera: `TRUE` para personal de PLATAFORMA, `FALSE` para usuarios de Moodle o anónimos. |
| `fecha_creacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Fecha y hora de inserción del registro en el sistema. |
| `fecha_actualizacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Fecha y hora de la última modificación del registro. |

---

### 3.2. Tabla `usuario`
Centraliza todos los actores que interactúan con el sistema (personal de soporte y solicitantes), manteniendo la vinculación opcional con el identificador de usuario de Moodle (`moodle_user_id`).

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `id` | `SERIAL (INT4)` | 4 bytes | **PK** | No | Identificador único universal del usuario. |
| `rol_id` | `INT` | 4 bytes | **FK** (`rol.id`) | No | Referencia al rol asignado. Determina si es administrativo o solicitante. |
| `nombre` | `VARCHAR` | 100 | - | No | Primer nombre o nombres del usuario. |
| `apellido` | `VARCHAR` | 100 | - | Sí | Apellidos del usuario (puede ser nulo en visitantes no registrados). |
| `correo` | `VARCHAR` | 150 | **UNIQUE** | No | Correo institucional o personal único para notificaciones y trazabilidad de tickets. |
| `contrasenia` | `VARCHAR` | 255 | - | Sí | Hash cifrado obligatorio para internos; nulo para docentes, alumnos y visitantes. |
| `sesion` | `BOOLEAN` | 1 byte | - | No | Bandera de seguridad. `TRUE` solo para Director y Técnico; `FALSE` para los demás. |
| `moodle_user_id` | `INT` | 4 bytes | - | Sí | ID original del usuario dentro de la base de Moodle (`mdl_user.id`). Nulo para visitantes. |
| `activo` | `BOOLEAN` | 1 byte | - | No | Estado lógico del usuario para deshabilitación temporal sin romper integridad referencial. |
| `fecha_creacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Fecha y hora de creación o registro automático desde Moodle/Bot. |
| `fecha_actualizacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Fecha y hora de la última actualización de datos. |

---

### 3.3. Tabla `categoria`
Clasifica la naturaleza de los incidentes reportados para orientar tanto la asignación de técnicos como el clasificador NLP.

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `id` | `SERIAL (INT4)` | 4 bytes | **PK** | No | Identificador numérico de la categoría de soporte. |
| `nombre` | `VARCHAR` | 100 | - | No | Nombre descriptivo de la temática. |
| `descripcion` | `TEXT` | Variable | - | Sí | Explicación detallada del tipo de problemas que abarca para guiar la asignación y clasificador NLP. |
| `activo` | `BOOLEAN` | 1 byte | - | No | Permite archivar categorías sin eliminar historiales de tickets antiguos. |
| `fecha_creacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Marca temporal de creación. |
| `fecha_actualizacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Marca temporal de última modificación. |

---

### 3.4. Tabla `prioridad`
Parametriza los niveles de urgencia, el orden de prioridad en las colas de atención y el tiempo límite de resolución (SLA).

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `id` | `SERIAL (INT4)` | 4 bytes | **PK** | No | Identificador numérico de la prioridad. |
| `nombre` | `VARCHAR` | 50 | - | No | Etiqueta visual de la prioridad. |
| `codigo` | `VARCHAR` | 20 | **UNIQUE** | No | Código estándar único de negocio para reglas internas. |
| `peso_nivel` | `INT` | 4 bytes | - | No | Valor numérico ordinal (`1`, `2`, `3`, `4`) para ordenar colas de atención por severidad. |
| `sla_horas_resolucion` | `INT` | 4 bytes | - | No | Tiempo máximo de resolución comprometido (en horas), base para el cálculo del MTTR. |
| `activo` | `BOOLEAN` | 1 byte | - | No | Define si la prioridad está disponible para nuevas asignaciones. |
| `fecha_creacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Marca temporal de creación. |
| `fecha_actualizacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Marca temporal de última modificación. |

---

### 3.5. Tabla `usuario_categoria` (Clase Asociativa)
Resuelve la relación muchos a muchos (`0..*` a `1..*`) entre `usuario` (técnicos) y `categoria`, definiendo las áreas de especialidad que cada técnico puede atender.

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `usuario_id` | `INT` | 4 bytes | **PK, FK** (`usuario.id`) | No | Referencia al técnico autorizado (`usuarios.id`). |
| `categoria_id` | `INT` | 4 bytes | **PK, FK** (`categoria.id`) | No | Referencia a la categoría que el técnico tiene asignada para resolver (`categorias.id`). |

---

### 3.6. Tabla `usuario_prioridad` (Clase Asociativa)
Resuelve la relación muchos a muchos (`0..*` a `0..*`) entre `usuario` (técnicos) y `prioridad`, definiendo qué niveles de severidad está habilitado a atender cada técnico.

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `usuario_id` | `INT` | 4 bytes | **PK, FK** (`usuario.id`) | No | Referencia al técnico autorizado (`usuarios.id`). |
| `prioridad_id` | `INT` | 4 bytes | **PK, FK** (`prioridad.id`) | No | Referencia al nivel de prioridad que el técnico puede atender (`prioridades.id`). |

---

### 3.7. Tabla `ticket`
Entidad nuclear del esquema. Registra el ciclo de vida completo de un incidente, relacionando al usuario solicitante (`apertura`), al técnico responsable (`atiende`), el nivel de prioridad (`prioriza`), el hilo de correo electrónico y las marcas de tiempo para el cálculo de indicadores (`FRT` y `MTTR`).

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `id` | `SERIAL (INT4)` | 4 bytes | **PK** | No | Identificador numérico del ticket. |
| `codigo` | `VARCHAR` | 20 | **UNIQUE** | No | Código visible autogenerado (ej. `TCK-105`) para insertar en el asunto del correo y facilitar el parseo. |
| `conversacion_id` | `INT` | 4 bytes | **UNIQUE, FK** (`conversacion.id`) | No | Referencia 1:1 a la conversación (`conversacion.id`) de la cual se levantó el ticket. |
| `solicitante_id` | `INT` | 4 bytes | **FK** (`usuario.id`) | No | Referencia al usuario (`usuarios.id`) Docente, Estudiante o Visitante que levantó el ticket desde el bot. |
| `tecnico_asignado_id` | `INT` | 4 bytes | **FK** (`usuario.id`) | Sí | Referencia al técnico responsable principal (`usuarios.id`). Puede iniciar nulo si aún no hay técnico disponible. |
| `prioridad_id` | `INT` | 4 bytes | **FK** (`prioridad.id`) | No | Nivel de prioridad (`prioridades.id`) especificado al levantar el ticket. |
| `asunto` | `VARCHAR` | 200 | - | No | Título resumido del incidente que también se usa como `Subject` del hilo de correo. |
| `descripcion` | `TEXT` | Variable | - | No | Detalle del problema consolidado por el bot al momento de escalar el caso. |
| `estado` | `VARCHAR` | 40 | - | No | Estado actual: `'EN_ESPERA'`, `'ESPERANDO_POR_CLIENTE'`, `'CLIENTE_ESPERANDO_RESPUESTA'`, `'RESUELTO'`, `'CERRADO'`. |
| `correo_hilo` | `VARCHAR` | 255 | - | Sí | Identificador del primer correo enviado (RF-10) para encadenar todo el hilo bajo una misma conversación. |
| `fecha_creacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Fecha y hora exacta de apertura del ticket ($t_0$ para calcular `FRT` y `MTTR`). |
| `fecha_respuesta` | `TIMESTAMPTZ` | 8 bytes | - | Sí | Marca temporal de cuando el equipo de soporte envía la primera respuesta ($\text{primera\_respuesta\_en} - \text{created\_at} = \text{FRT}$). |
| `fecha_resuelto` | `TIMESTAMPTZ` | 8 bytes | - | Sí | Marca temporal de cuando el ticket pasa al estado `'RESUELTO'` ($\text{resuelto\_en} - \text{created\_at} = \text{MTTR}$). |
| `fecha_cierre` | `TIMESTAMPTZ` | 8 bytes | - | Sí | Fecha y hora de cierre definitivo del ticket. |
| `fecha_actualizacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Fecha y hora del último cambio de estado o actualización. |

---

### 3.8. Tabla `ticket_categoria` (Clase Asociativa)
Resuelve la relación muchos a muchos (`0..*` a `1..*`) entre `ticket` y `categoria`, permitiendo que un mismo ticket esté clasificado bajo una o múltiples categorías simultáneamente.

| Nombre del Campo | Tipo de Dato | Tamaño | Llave (PK/FK) | Nulo | Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `ticket_id` | `INT` | 4 bytes | **PK, FK** (`ticket.id`) | No | Referencia al ticket (`tickets.id`). |
| `categoria_id` | `INT` | 4 bytes | **PK, FK** (`categoria.id`) | No | Referencia a cada categoría asociada al problema (`categorias.id`). Permite 1 o N categorías por ticket. |

---

### 3.9. Tabla `ticket_mensaje`
Almacena cada interacción o respuesta dentro del hilo de conversación de un ticket (`1` ticket posee `1..*` mensajes), independientemente de si el mensaje ingresó desde la plataforma web o fue parseado desde un correo electrónico entrante.

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Uso del Dato / Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `id` | `SERIAL (INT4)` | 4 bytes | **PK** | No | Identificador único de la respuesta dentro del hilo. |
| `ticket_id` | `INT` | 4 bytes | **FK** (`ticket.id`) | No | Referencia al ticket padre (`tickets.id`) al que pertenece esta respuesta. |
| `usuario_id` | `INT` | 4 bytes | **FK** (`usuario.id`) | Sí | Referencia a `usuarios.id`. Obligatorio si responde un Técnico/Director; Opcional (`NULL`) si responde un correo externo no registrado. |
| `tipo_emisor` | `VARCHAR` | 20 | - | No | Diferenciador estricto: `'SOPORTE'` (equipo técnico/director) o `'CLIENTE'` (solicitante o tercero externo). |
| `canal_origen` | `VARCHAR` | 20 | - | No | Vía por la que entró el mensaje: `'WEB'` o `'EMAIL'` (parseado desde correo entrante). |
| `remitente_email` | `VARCHAR` | 150 | - | No | Correo electrónico de quien emite el mensaje. Garantiza saber quién respondió aunque `usuario_id` sea `NULL`. |
| `remitente_nombre` | `VARCHAR` | 150 | - | Sí | Nombre visible del remitente (extraído de la sesión web del técnico o de la cabecera `From:` del correo). |
| `cuerpo_mensaje` | `TEXT` | Variable | - | No | Contenido limpio de la respuesta (texto o HTML sanitizado sin el historial repetido del correo). |
| `correo_message_id` | `VARCHAR` | 255 | - | Sí | Header `Message-ID` único del protocolo de correo para evitar duplicar correos al parsear. |
| `fecha_creacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Fecha y hora exacta en que se registró la respuesta en el hilo. |

> **Nota sobre consistencia entre Diagrama y Diccionario:** En `Diagrama Conceptual.jpg` los campos se nombran `remitente_correo` y `correo_mensaje_id` (`int`), mientras que en `Volumen de datos.xlsx` están especificados físicamente como `remitente_email` (`VARCHAR(150)`) y `correo_message_id` (`VARCHAR(255)`).

---

### 3.10. Tabla `ticket_adjuntos`
Registra los metadatos y rutas de almacenamiento de los archivos adjuntos asociados a un mensaje específico dentro del hilo (`1` `ticket_mensaje` puede tener `0..*` `ticket_adjuntos`).

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `id` | `SERIAL (INT4)` | 4 bytes | **PK** | No | Identificador único del registro del archivo adjunto. |
| `mensaje_id` | `INT` | 4 bytes | **FK** (`ticket_mensaje.id`) | No | Referencia a la respuesta del hilo (`ticket_mensajes.id`) a la que pertenece el archivo. |
| `nombre_original` | `VARCHAR` | 255 | - | No | Nombre real con el que el cliente o técnico subió el archivo para mostrarlo en la interfaz. |
| `extension` | `VARCHAR` | 20 | - | No | Extensión del archivo (`pdf`, `png`, `jpg`, `docx`) para identificar el icono o tipo de archivo en el frontend. |
| `nombre_almacenado` | `VARCHAR` | 255 | - | No | Nombre único renombrado por el backend (`UUID`) al guardarlo en el servidor para evitar que dos archivos con el mismo nombre se sobrescriban. |
| `ruta_almacenado` | `TEXT` | Variable | - | No | Directorio físico o ruta relativa/URL donde se encuentra alojado el archivo dentro del servidor. |
| `fecha_creacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Fecha y hora en que se registró el archivo. |

---

### 3.11. Tabla `conversacion`
Registra la sesión o hilo conversacional previo (por ejemplo desde el bot) a partir del cual se pueden intercambiar mensajes y escalar un ticket.

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `id` | `SERIAL (INT4)` | 4 bytes | **PK** | No | Identificador único de la conversación. |
| `fecha_creacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Fecha y hora en que se inició la conversación. |

---

### 3.12. Tabla `mensaje`
Almacena los mensajes ordenados que pertenecen a una `conversacion` antes o durante el escalamiento del incidente.

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `id` | `SERIAL (INT4)` | 4 bytes | **PK** | No | Identificador único del mensaje de conversación. |
| `conversacion_id` | `INT` | 4 bytes | **FK** (`conversacion.id`) | No | Referencia a la conversación (`conversacion.id`) a la que pertenece este mensaje. |
| `orden` | `INT` | 4 bytes | - | No | Orden secuencial de los mensajes dentro de la conversación. |
| `contenido` | `VARCHAR` | 255 | - | No | Contenido textual del mensaje. |
| `origen` | `VARCHAR` | 35 | - | No | Origen del mensaje dentro de la conversación. |
| `fecha_creacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Fecha y hora en que se registró el mensaje. |

---

### 3.13. Tabla `faq`
Almacena preguntas frecuentes y sus respuestas registradas por usuarios autorizados para consulta rápida o apoyo del bot.

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `id` | `SERIAL (INT4)` | 4 bytes | **PK** | No | Identificador único de la pregunta frecuente. |
| `usuario_id` | `INT` | 4 bytes | **FK** (`usuario.id`) | No | Referencia al usuario (`usuario.id`) que creó la entrada FAQ. |
| `pregunta` | `VARCHAR` | 255 | - | No | Pregunta común registrada. |
| `respuesta` | `VARCHAR` | 255 | - | No | Posible respuesta o solución asociada. |
| `fecha_creacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Fecha y hora en que se registró el FAQ. |

---

### 3.14. Tabla `notificaciones`
Gestiona las alertas internas mostradas en la interfaz para notificar eventos sobre tickets, asignaciones o recordatorios.

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `id` | `SERIAL (INT4)` | 4 bytes | **PK** | No | Identificador único autoincremental de la notificación. |
| `usuario_id` | `BIGINT` | 8 bytes | **FK** (`usuario.id`) | No | Identificador del usuario destinatario de la notificación (cascada). |
| `tipo` | `VARCHAR` | 60 | - | No | Código del evento. |
| `titulo` | `VARCHAR` | 191 | - | No | Título breve y descriptivo mostrado en la lista de avisos de la campana. |
| `mensaje` | `TEXT` | Variable | - | No | Contenido detallado del aviso o requerimiento. |
| `ticket_id` | `BIGINT` | 8 bytes | **FK** (`ticket.id`) | Sí | Identificador del ticket asociado a la alerta para permitir redirección directa (`null on delete`). |
| `datos` | `VARCHAR` | 255 | - | Sí | Metadatos y contexto serializados (código del ticket, prioridad, horas de inactividad, etc.). |
| `leida` | `BOOLEAN` | 1 byte | - | No | Indicador de lectura (`false` = no leída / activa badge rojo, `true` = leída). |
| `fecha_leida` | `TIMESTAMPTZ` | 8 bytes | - | Sí | Fecha y hora en la que el usuario abrió o marcó la notificación como leída. |
| `fecha_creacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Fecha y hora de generación de la alerta (indexada para orden cronológico). |
| `fecha_actualizacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Fecha y hora de la última modificación del registro. |

---

### 3.15. Tabla `asignacion`
Registra la cabecera de cada trámite de asignación o solicitud de cambio de técnico sobre un ticket (`SOLICITUD_TECNICO` o `ASIGNACION_DIRECTA`) y su resolución por parte de Dirección.

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `id` | `SERIAL (INT4)` | 4 bytes | **PK** | No | Identificador único autoincremental del trámite o solicitud de asignación. |
| `ticket_id` | `BIGINT` | 8 bytes | **FK** (`ticket.id`) | No | Identificador del ticket asociado al trámite de asignación. |
| `estado` | `VARCHAR` | 20 | - | No | Estado actual de la solicitud: `'PENDIENTE'`, `'APROBADA'` o `'RECHAZADA'`. |
| `tipo_origen` | `VARCHAR` | 30 | - | No | Origen del movimiento: `'SOLICITUD_TECNICO'` o `'ASIGNACION_DIRECTA'`. |
| `motivo_solicitud` | `TEXT` | Variable | - | Sí | Justificación técnica emitida por el solicitante o director al iniciar la asignación. |
| `motivo_resolucion` | `TEXT` | Variable | - | Sí | Fundamentación u observación emitida por la Dirección al aprobar o rechazar la solicitud. |
| `fecha_creacion` | `TIMESTAMPTZ` | 8 bytes | - | No | Fecha y hora exacta en que se registró la solicitud o asignación directa. |
| `fecha_resolucion` | `TIMESTAMPTZ` | 8 bytes | - | Sí | Fecha y hora en que el director aprobó o rechazó el trámite. |

---

### 3.16. Tabla `usuario_asignacion`
Registra los usuarios que participan en cada trámite de `asignacion` según el rol que desempeñan (`SOLICITANTE`, `TECNICO_ASIGNADO` o `APROBADOR`) y el momento exacto de su intervención.

| Nombre del Campo | Tipo de Dato | Tamaño | Llave | Nulo | Descripción |
| :--- | :--- | :--- | :---: | :---: | :--- |
| `id` | `SERIAL (INT4)` | 4 bytes | **PK** | No | Identificador único autoincremental de la participación en el trámite. |
| `asignacion_id` | `BIGINT` | 8 bytes | **FK** (`asignacion.id`) | No | Identificador de la cabecera de asignación a la que pertenece. |
| `usuario_id` | `BIGINT` | 8 bytes | **FK** (`usuario.id`) | No | Identificador del usuario involucrado en el trámite. |
| `rol_participacion` | `VARCHAR` | 30 | - | No | Papel que cumple el usuario: `'SOLICITANTE'`, `'TECNICO_ASIGNADO'` o `'APROBADOR'`. |
| `fecha_accion` | `TIMESTAMPTZ` | 8 bytes | - | No | Fecha y hora exacta en que el usuario ejecutó su intervención dentro del trámite. |

---

## 4. Resumen de Relaciones y Llaves Foráneas

| Tabla Origen | Columna FK | Tabla Destino | Cardinalidad (Diagrama) | Rol de la Relación |
| :--- | :--- | :--- | :---: | :--- |
| `usuario` | `rol_id` | `rol(id)` | `0..*` → `1` | **asigna:** Un rol es asignado a múltiples usuarios. |
| `usuario_categoria` | `usuario_id`, `categoria_id` | `usuario(id)`, `categoria(id)` | `0..*` ↔ `1..*` | Especialidades/categorías asignadas a cada técnico. |
| `usuario_prioridad` | `usuario_id`, `prioridad_id` | `usuario(id)`, `prioridad(id)` | `0..*` ↔ `0..*` | Niveles de prioridad habilitados para cada técnico. |
| `ticket` | `conversacion_id` | `conversacion(id)` | `0..1` → `1` | **origina:** Relación 1 a 1 con la conversación origen desde la cual se levantó el ticket. |
| `ticket` | `prioridad_id` | `prioridad(id)` | `0..*` → `1` | **prioriza:** Define el SLA y severidad del ticket. |
| `ticket` | `solicitante_id` | `usuario(id)` | `0..*` → `1` | **apertura:** Usuario que abre el ticket. |
| `ticket` | `tecnico_asignado_id` | `usuario(id)` | `0..*` → `1` (nullable) | **atiende:** Técnico responsable asignado al ticket. |
| `ticket_categoria` | `ticket_id`, `categoria_id` | `ticket(id)`, `categoria(id)` | `0..*` ↔ `1..*` | Clasificación de un ticket en una o varias categorías. |
| `ticket_mensaje` | `ticket_id` | `ticket(id)` | `1..*` → `1` | **pertenece:** Mensajes que conforman el hilo del ticket. |
| `ticket_mensaje` | `usuario_id` | `usuario(id)` | `0..*` → `0..1` (nullable) | **emite:** Usuario registrado que envía el mensaje (nulo si es correo externo). |
| `ticket_adjuntos` | `mensaje_id` | `ticket_mensaje(id)` | `0..*` → `1` | **pertenece:** Archivos adjuntos incluidos en un mensaje del hilo. |
| `mensaje` | `conversacion_id` | `conversacion(id)` | `1..*` → `1` | **contiene:** Mensajes secuenciales que pertenecen a una conversación. |
| `faq` | `usuario_id` | `usuario(id)` | `0..*` → `1` | **crea:** Usuario que registró la pregunta frecuente. |
| `notificaciones` | `usuario_id` | `usuario(id)` | `0..*` → `1` | **recibe:** Usuario destinatario de la notificación. |
| `notificaciones` | `ticket_id` | `ticket(id)` | `0..*` → `0..1` (nullable) | **genera:** Ticket asociado opcionalmente a la alerta. |
| `asignacion` | `ticket_id` | `ticket(id)` | `0..*` → `1` | **registra trámite:** Ticket asociado al trámite de asignación o reasignación. |
| `usuario_asignacion` | `asignacion_id` | `asignacion(id)` | `1..*` → `1` | **involucra:** Participantes vinculados a una cabecera de asignación. |
| `usuario_asignacion` | `usuario_id` | `usuario(id)` | `0..*` → `1` | **participa:** Usuario que interviene como `SOLICITANTE`, `TECNICO_ASIGNADO` o `APROBADOR`. |

---

## 5. Consolidado de Volumen Físico por Tabla

A partir de las especificaciones de bytes del archivo **Volumen de datos.xlsx**, el peso estructural por fila (sumando tipos de tamaño fijo `INT`/`SERIAL`/`BOOLEAN`/`TIMESTAMPTZ` y longitudes máximas declaradas en `VARCHAR`, sin contar columnas `TEXT` de longitud variable) se distribuye de la siguiente manera:

| # | Tabla | Total Columnas | Bytes Fijos (`INT`, `BIGINT`, `BOOL`, `TIMESTAMPTZ`) | Límite Máx. `VARCHAR` Declarado | Campos `TEXT` (Variables) | Peso Base + `VARCHAR` Máx. por Registro |
| :-: | :--- | :-: | :-: | :-: | :-: | :-: |
| 1 | `rol` | 6 | 21 bytes | 50 B | 1 (`descripcion`) | **71 bytes** + `TEXT` |
| 2 | `usuario` | 11 | 30 bytes | 605 B | 0 | **635 bytes** |
| 3 | `categoria` | 6 | 21 bytes | 100 B | 1 (`descripcion`) | **121 bytes** + `TEXT` |
| 4 | `prioridad` | 8 | 29 bytes | 70 B | 0 | **99 bytes** |
| 5 | `usuario_categoria` | 2 | 8 bytes | 0 B | 0 | **8 bytes** |
| 6 | `usuario_prioridad` | 2 | 8 bytes | 0 B | 0 | **8 bytes** |
| 7 | `ticket` | 15 | 60 bytes | 515 B | 1 (`descripcion`) | **575 bytes** + `TEXT` |
| 8 | `ticket_categoria` | 2 | 8 bytes | 0 B | 0 | **8 bytes** |
| 9 | `ticket_mensaje` | 10 | 20 bytes | 595 B | 1 (`cuerpo_mensaje`) | **615 bytes** + `TEXT` |
| 10 | `ticket_adjuntos` | 7 | 16 bytes | 530 B | 1 (`ruta_almacenado`) | **546 bytes** + `TEXT` |
| 11 | `conversacion` | 2 | 12 bytes | 0 B | 0 | **12 bytes** |
| 12 | `mensaje` | 6 | 20 bytes | 290 B | 0 | **310 bytes** |
| 13 | `faq` | 5 | 16 bytes | 510 B | 0 | **526 bytes** |
| 14 | `notificaciones` | 11 | 45 bytes | 506 B | 1 (`mensaje`) | **551 bytes** + `TEXT` |
| 15 | `asignacion` | 8 | 28 bytes | 50 B | 2 (`motivo_solicitud`, `motivo_resolucion`) | **78 bytes** + `TEXT` |
| 16 | `usuario_asignacion` | 5 | 28 bytes | 30 B | 0 | **58 bytes** |
