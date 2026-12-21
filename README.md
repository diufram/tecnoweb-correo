# TecnoWeb Correo - Mesa de Ayuda

Sistema de tickets de soporte controlado por comandos via email.
Recibe correos (POP3), interpreta el comando del **asunto** y responde en HTML (SMTP).

## Requisitos

- Java 21
- PostgreSQL
- Servidor de correo con POP3/SMTP

## Configuracion

Copia `.env.example` a `.env` y completa los valores (ver comentarios en el archivo).
Los adjuntos de los tickets se guardan en la carpeta `PATH_FILE` (obligatoria solo si llegan tickets con adjuntos) y cada uno puede pesar hasta `ADJUNTOS_MAX_MB` MB (por defecto 10).
Opcional: `SEED_ADMIN_EMAIL` define el correo del usuario `DIRECTOR` inicial y `SEED_CONTRASENIA` la contrasenia de los usuarios sembrados.

### Conexión a PostgreSQL mediante Túnel SSH (VPS)

Si tu base de datos PostgreSQL está en un VPS que requiere **túnel SSH** (como en la pestaña SSH de DBeaver), habilita las siguientes variables en `.env` y tanto el servidor como los comandos de `ConsolaBd` abrirán y cerrarán el túnel automáticamente:

```env
DB_HOST=127.0.0.1
DB_PORT=5432
DB_DATABASE=mesa-ayuda
DB_USER=postgres
DB_PASS=123

DB_SSH_ENABLED=true
DB_SSH_HOST=162.243.204.100
DB_SSH_PORT=22
DB_SSH_USER=tu_usuario_ssh
DB_SSH_PASS=tu_contrasenia_ssh
```
*(Para conexiones directas sin túnel SSH, deja `DB_SSH_ENABLED=false` o comenta las variables `DB_SSH_*`).*

## Ejecucion y Comandos del Proyecto

> **Nota para Windows (PowerShell / CMD):** usa `.\mvnw.cmd` y mantén entre comillas los parámetros `"-Dexec.mainClass=..."` y `"-Dexec.args=..."` (PowerShell separa los puntos si no llevan comillas). En **Linux / macOS / Git Bash** usa `./mvnw`.

### 1. Levantar el proyecto

1. **(Opcional) Levantar PostgreSQL con Docker:**

```bash
docker compose up -d
```

2. **Compilar y levantar el servidor de mesa de ayuda por correo** (al iniciar también aplica automáticamente las migraciones pendientes):

**Windows (PowerShell / CMD):**
```powershell
.\mvnw.cmd compile exec:java
```

**Linux / macOS / Git Bash:**
```bash
./mvnw compile exec:java
```

*(Alternativa empaquetando el JAR ejecutable)*:
```powershell
.\mvnw.cmd clean package -DskipTests
java -jar target/tecnoweb-correo-1.0-SNAPSHOT.jar
```

3. **(Opcional) Probar la conexión POP3/IMAP y envío SMTP:**

**Windows (PowerShell / CMD):**
```powershell
.\mvnw.cmd compile exec:java "-Dexec.mainClass=com.tecnoweb.correo.ConsolaCorreo" "-Dexec.args=probar destinatario@correo.com"
```

**Linux / macOS / Git Bash:**
```bash
./mvnw compile exec:java -Dexec.mainClass="com.tecnoweb.correo.ConsolaCorreo" -Dexec.args="probar destinatario@correo.com"
```

---

### 2. Eliminar tablas, reconstruir la BD y cargar seeders (en un solo comando)

Si necesitas **borrar todas las tablas**, **volver a crear todo el esquema desde cero** con Flyway y **cargar los seeders** en un solo paso:

- **Reconstrucción limpia + seeders esenciales** (roles, categorías, prioridades, usuarios base y FAQ):

**Windows (PowerShell / CMD):**
```powershell
.\mvnw.cmd compile exec:java "-Dexec.mainClass=com.tecnoweb.correo.core.database.ConsolaBd" "-Dexec.args=reconstruir --confirm"
```

**Linux / macOS / Git Bash:**
```bash
./mvnw compile exec:java -Dexec.mainClass="com.tecnoweb.correo.core.database.ConsolaBd" -Dexec.args="reconstruir --confirm"
```

- **Reconstrucción limpia + seeders esenciales + volumen de 50 tickets para reportes y demostración:**

**Windows (PowerShell / CMD):**
```powershell
.\mvnw.cmd compile exec:java "-Dexec.mainClass=com.tecnoweb.correo.core.database.ConsolaBd" "-Dexec.args=reconstruir --confirm --volumen"
```

**Linux / macOS / Git Bash:**
```bash
./mvnw compile exec:java -Dexec.mainClass="com.tecnoweb.correo.core.database.ConsolaBd" -Dexec.args="reconstruir --confirm --volumen"
```

---

### 3. Comandos individuales de Base de Datos y Seeders (paso a paso)

1. **Eliminar todas las tablas (resetear esquema `public` — destructivo, solo pruebas/desarrollo):**

**Windows (PowerShell / CMD):**
```powershell
.\mvnw.cmd compile exec:java "-Dexec.mainClass=com.tecnoweb.correo.core.database.ConsolaBd" "-Dexec.args=reset --confirm"
```

**Linux / macOS / Git Bash:**
```bash
./mvnw compile exec:java -Dexec.mainClass="com.tecnoweb.correo.core.database.ConsolaBd" -Dexec.args="reset --confirm"
```

2. **Reconstruir tablas / Migrar la base de datos** (aplica con Flyway `V1`..`V20` de `src/main/resources/db/migration`; no borra datos):

**Windows (PowerShell / CMD):**
```powershell
.\mvnw.cmd compile exec:java "-Dexec.mainClass=com.tecnoweb.correo.core.database.ConsolaBd" "-Dexec.args=migrar"
```

**Linux / macOS / Git Bash:**
```bash
./mvnw compile exec:java -Dexec.mainClass="com.tecnoweb.correo.core.database.ConsolaBd" -Dexec.args="migrar"
```

3. **Cargar seeders esenciales para que funcione el proyecto** (5 roles, 12 categorías de Moodle, 4 prioridades `URGENTE`/`ALTA`/`MEDIA`/`BAJA`, usuarios base Director/Técnicos/Docente/Estudiante y 17 preguntas frecuentes FAQ; idempotente):

**Windows (PowerShell / CMD):**
```powershell
.\mvnw.cmd compile exec:java "-Dexec.mainClass=com.tecnoweb.correo.core.database.ConsolaBd" "-Dexec.args=seed"
```

**Linux / macOS / Git Bash:**
```bash
./mvnw compile exec:java -Dexec.mainClass="com.tecnoweb.correo.core.database.ConsolaBd" -Dexec.args="seed"
```

4. **Cargar seeder de volumen ejemplar (50 tickets para reportes CU7 y CU8):**

Siembra automáticamente las semillas base (si faltan) y genera en lote **50 tickets realistas de soporte Moodle**, técnicos adicionales (`8812345` Ana Pérez, `7421890` Luis Camacho, `6354910` Carla Mendoza), solicitantes adicionales (incluyendo `7654321` Carlos Rojas), **20 conversaciones con el bot** (`RESUELTO`, `ESCALADO` y `NO_RESUELTO`), mensajes con tiempos de pausa reales, alertas de SLA, reaperturas, solicitudes de reasignación pendientes, cierres automáticos (`CORRECTO`) y manuales (`MANUAL` con motivos agrupados), historial y notificaciones:

**Windows (PowerShell / CMD):**
```powershell
.\mvnw.cmd compile exec:java "-Dexec.mainClass=com.tecnoweb.correo.core.database.ConsolaBd" "-Dexec.args=seed-volumen"
```

**Linux / macOS / Git Bash:**
```bash
./mvnw compile exec:java -Dexec.mainClass="com.tecnoweb.correo.core.database.ConsolaBd" -Dexec.args="seed-volumen"
```

## Comandos por email

Se envian en el **Asunto** del correo.

| Caso de uso | Comando |
|---|---|
| Global | `HELP[]` |
| CU1 Usuarios | `LIST_USUARIO[rol_codigo="TEC", activo=true, categoria_id=2, prioridad_codigo="ALTA", buscar="ana", pagina=1, limite=20]` |
| CU1 Usuarios | `VIEW_USUARIO[ci="8812345"]` |
| CU1 Usuarios | `INSERT_USUARIO[ci="8812345", nombre="Ana", apellido="Pérez", correo="ana@uagrm.edu.bo", rol_codigo="TEC", categoria_ids=[1,2,5], prioridad_codigos=["ALTA","MEDIA"]]` |
| CU1 Usuarios | `UPDATE_USUARIO[ci="8812345", nombre="Ana", apellido="Pérez", correo="ana@uagrm.edu.bo", rol_codigo="TEC", activo=true, categoria_ids=[1,2,3], prioridad_codigos=["ALTA"]]` |
| CU1 Usuarios | `DELETE_USUARIO[ci="8812345"]` |
| CU1 Usuarios | `LIST_ROL[]` |
| CU2 Chat con el bot | `CREATE_INTERACCION[mensaje="No puedo subir mi tarea en Cálculo"]` |
| CU2 Chat con el bot | `CREATE_INTERACCION[mensaje=@cuerpo]` (el mensaje va en el cuerpo del correo) |
| CU2 Chat con el bot | `VIEW_INTERACCION[]` |
| CU3 Categoria | `LIST_CATEGORIA[activo=true, buscar="tarea", pagina=1, limite=20]` |
| CU3 Categoria | `VIEW_CATEGORIA[id=3]` |
| CU3 Categoria | `INSERT_CATEGORIA[nombre="Error 404", descripcion="La página del curso devuelve un error 404"]` |
| CU3 Categoria | `UPDATE_CATEGORIA[id=3, nombre="Error 404", descripcion="No se puede entregar la tarea", activo=true]` |
| CU3 Categoria | `DELETE_CATEGORIA[id=3]` |
| CU3 Prioridad | `LIST_PRIORIDAD[activo=true]` |
| CU3 Prioridad | `VIEW_PRIORIDAD[codigo="ALTA"]` |
| CU3 Prioridad | `INSERT_PRIORIDAD[codigo="ALTA", nombre="Alta", peso_nivel=1, sla_horas_resolucion=8]` |
| CU3 Prioridad | `UPDATE_PRIORIDAD[codigo="ALTA", nombre="Alta", peso_nivel=2, sla_horas_resolucion=12, activo=true]` |
| CU3 Prioridad | `DELETE_PRIORIDAD[codigo="BAJA"]` |
| CU3 FAQ | `LIST_FAQ[activo=true, buscar="tarea", pagina=1, limite=20]` |
| CU3 FAQ | `VIEW_FAQ[id=5]` |
| CU3 FAQ | `INSERT_FAQ[pregunta="¿Cómo subo una tarea?", respuesta=@cuerpo]` |
| CU3 FAQ | `UPDATE_FAQ[id=5, pregunta="¿Cómo subo una tarea?", respuesta=@cuerpo, activo=true]` |
| CU3 FAQ | `DELETE_FAQ[id=5]` |
| CU4 Ticket | `INSERT_TICKET[asunto="Error al ver mis notas", prioridad_codigo="MEDIA", categoria_ids=[3]]` (la descripción es el cuerpo del correo y los adjuntos son los del correo; lo envía el solicitante) |
| CU4 Ticket | `LIST_TICKET[estado="CLIENTE_ESPERANDO_RESPUESTA", prioridad_codigo="ALTA", categoria_id=2, tecnico_ci="8812345", solicitante_ci="7654321", desde=2026-12-01, hasta=2026-12-31, pagina=1, limite=20]` |
| CU4 Ticket | `VIEW_TICKET[codigo="TCK-0000105"]` |
| CU4 Ticket | `VIEW_ADJUNTO[id=7]` |
| CU4 Ticket | `UPDATE_TICKET[codigo="TCK-0000105", descripcion=@cuerpo, estado="RESUELTO"]` |
| CU4 Ticket | `UPDATE_TICKET[codigo="TCK-0000105", estado="CERRADO"]` |
| CU4 Ticket | `DELETE_TICKET[codigo="TCK-0000104", motivo="Duplicado de TCK-0000098"]` |
| CU4 Asignacion | `LIST_ASIGNACION[ticket_codigo="TCK-0000105", estado="PENDIENTE", tipo_origen="SOLICITUD_TECNICO", pagina=1, limite=20]` |
| CU4 Asignacion | `VIEW_ASIGNACION[id=33]` |
| CU4 Asignacion | `INSERT_ASIGNACION[ticket_codigo="TCK-0000105", tecnico_ci="213", motivo="Luis conoce el curso de Cálculo"]` |
| CU4 Asignacion | `UPDATE_ASIGNACION[id=33, estado="RECHAZADA", motivo_resolucion="Ana ya lo está atendiendo"]` |
| CU5 Mensaje | `INSERT_TICKET_MENSAJE[ticket_codigo="TCK-0000105"]` (el mensaje es el cuerpo del correo y los archivos adjuntos del correo viajan al solicitante) |
| CU5 Notificacion | `LIST_NOTIFICACION[leida=false, tipo="TICKET_ASIGNADO", pagina=1, limite=20]` |
| CU5 Notificacion | `VIEW_NOTIFICACION[id=58]` |
| CU6 Bandeja | `LIST_BANDEJA[tipo="POR_RESPONDER", pagina=1, limite=20]` |
| CU6 Historial | `LIST_TICKET_HISTORIAL[ticket_codigo="TCK-0000105", tipo_evento="ASIGNACION"]` |
| CU6 Auditoria | `LIST_AUDITORIA_BOT[estado="RESUELTO", usuario_ci="7654321", desde=2026-12-01, hasta=2026-12-15, pagina=1, limite=20]` |
| CU6 Auditoria | `VIEW_AUDITORIA_BOT[id=42]` |
| CU7 FRT | `VIEW_FRT_USUARIO[usuario_ci="8812345", desde=2026-11-01, hasta=2026-11-30, categoria_id=2, prioridad_codigo="ALTA"]` |
| CU7 FRT | `LIST_FRT_USUARIO[rol="TECNICO", usuario_cis=["8812345","213"]]` |
| CU7 FRT | `VIEW_FRT_GENERAL[desde=2026-08-01, hasta=2026-12-15]` |
| CU7 MTTR | `VIEW_MTTR_USUARIO[usuario_ci="8812345", prioridad_codigo="ALTA"]` |
| CU7 MTTR | `LIST_MTTR_USUARIO[rol="TECNICO", categoria_id=2]` |
| CU7 MTTR | `VIEW_MTTR_GENERAL[desde=2026-08-01, hasta=2026-12-15, prioridad_codigo="ALTA"]` |
| CU8 Reportes | `LIST_REPORTE_TICKET_USUARIO[tipo_usuario="SOLICITANTE", usuario_cis=["7654321"], desde=2026-11-01, hasta=2026-11-30]` |
| CU8 Reportes | `LIST_REPORTE_TICKET_CATEGORIA[categoria_ids=[1,3], prioridad_codigo="ALTA"]` |
| CU8 Reportes | `LIST_REPORTE_TICKET_PRIORIDAD[prioridad_codigos=["ALTA","MEDIA"], categoria_id=2]` |
| CU8 Reportes | `VIEW_REPORTE_BOT[desde=2026-12-01, hasta=2026-12-15]` |
| CU8 Reportes | `LIST_REPORTE_CIERRE[tipo_cierre="CORRECTO", tecnico_ci="8812345", pagina=1, limite=20]` |

### CU1 Usuarios: parámetros

En `HELP[]` los parámetros opcionales llevan `?` (por ejemplo, `rol?:string`); el `?` solo es notación de la ayuda, no se escribe en el comando. Los demás son obligatorios. En los ejemplos de arriba se muestran todos los opcionales; se pueden omitir.

| Comando | Obligatorios | Opcionales | Rol |
|---|---|---|---|
| `LIST_USUARIO` | — | `rol_codigo:string`, `activo:boolean`, `categoria_id:int`, `prioridad_codigo:string`, `buscar:string`, `pagina:int`, `limite:int` | DIRECTOR |
| `VIEW_USUARIO` | `ci:string` | — | DIRECTOR; TECNICO solo su propio `ci` |
| `INSERT_USUARIO` | `ci:string`, `nombre:string`, `apellido:string`, `correo:string`, `rol_codigo:string` | `categoria_ids:List<int>`, `prioridad_codigos:List<string>` | DIRECTOR |
| `UPDATE_USUARIO` | `ci:string` | `nombre:string`, `apellido:string`, `correo:string`, `rol_codigo:string`, `activo:boolean`, `categoria_ids:List<int>`, `prioridad_codigos:List<string>` | DIRECTOR |
| `DELETE_USUARIO` | `ci:string` | — | DIRECTOR |
| `LIST_ROL` | — | — | DIRECTOR |

`rol_codigo` es el código del rol: `DIR`, `TEC`, `DOC`, `EST` o `VIS` (usa `LIST_ROL[]` para verlos). Las categorías y prioridades solo se asignan a roles internos (`es_interno = true`: DIRECTOR y TECNICO); con un rol externo se rechazan.

### CU2 Chat con el bot: parámetros

Solo los usan los solicitantes (roles externos: DOCENTE, ESTUDIANTE y VISITANTE); DIRECTOR y TECNICO reciben error de permiso. El sistema identifica al solicitante por el correo desde el que escribe.

| Comando | Obligatorios | Opcionales | Qué hace |
|---|---|---|---|
| `CREATE_INTERACCION` | `mensaje:string` | — | Envía el mensaje al asistente y responde con su contestación. Continúa la última conversación abierta o abre una nueva. Si el mensaje trae un cierre ("gracias", "ya funcionó"…) y ninguna queja, la conversación pasa a `RESUELTO`. |
| `VIEW_INTERACCION` | — | — | Muestra la última conversación con su estado y todos sus mensajes. |

Las respuestas del asistente las genera Groq (`GROQ_API_KEY`) con las preguntas frecuentes activas y se guardan en la conversación. Una conversación sin respuesta del solicitante durante 2 horas pasa sola a `RESUELTO`, sin enviar correo.

### CU5 Respuestas y notificaciones: parámetros

Los tres comandos son del personal de plataforma (DIRECTOR y TECNICO).

| Comando | Obligatorios | Opcionales | Rol |
|---|---|---|---|
| `INSERT_TICKET_MENSAJE` | `ticket_codigo:string` (y el cuerpo del correo como mensaje) | adjuntos del correo | DIRECTOR en cualquier ticket; TECNICO solo en los suyos |
| `LIST_NOTIFICACION` | — | `leida:boolean`, `tipo:string`, `pagina:int`, `limite:int` | DIRECTOR, TECNICO (las propias) |
| `VIEW_NOTIFICACION` | `id:int` | — | DIRECTOR, TECNICO (las propias) |

`INSERT_TICKET_MENSAJE` guarda el mensaje en el ticket y se lo envía al solicitante, con los archivos adjuntos, dentro del hilo del ticket (`Re: [TCK-...]`). Si el ticket no tenía hilo, lo crea con ese mismo correo. Los archivos de un mensaje no pueden sumar más de `ADJUNTOS_MAX_MB`. `LIST_NOTIFICACION` y `VIEW_NOTIFICACION` marcan como leídas las notificaciones que muestran; la lista muestra el estado que tenían antes ("Nueva" o "Leída").

### CU6 Bandejas, historial y auditoría: parámetros

Los cuatro comandos son de consulta (no escriben nada) y son del personal de plataforma (DIRECTOR y TECNICO). Las bandejas salen ordenadas por el peso de la prioridad (la más urgente primero) y luego por antigüedad.

| Comando | Obligatorios | Opcionales | Rol |
|---|---|---|---|
| `LIST_BANDEJA` | `tipo:string` | `pagina:int`, `limite:int` | DIRECTOR todas; TECNICO solo las de sus tickets |
| `LIST_TICKET_HISTORIAL` | `ticket_codigo:string` | `tipo_evento:string` | DIRECTOR, TECNICO (cualquier ticket) |
| `LIST_AUDITORIA_BOT` | — | `estado:string`, `usuario_ci:string`, `desde:fecha`, `hasta:fecha`, `pagina:int`, `limite:int` | DIRECTOR, TECNICO |
| `VIEW_AUDITORIA_BOT` | `id:int` | — | DIRECTOR, TECNICO |

Bandejas de `LIST_BANDEJA` (`tipo`):

- `MIS_TICKETS`: tickets abiertos asignados al remitente.
- `POR_RESPONDER`: tickets del remitente en `CLIENTE_ESPERANDO_RESPUESTA`.
- `ESPERANDO_CLIENTE`: tickets del remitente en `ESPERANDO_POR_CLIENTE`.
- `SLA_EN_RIESGO`: tickets abiertos con evento `SLA_POR_VENCER` o `SLA_VENCIDO`, o que ya consumieron el 80 % de las `sla_horas_resolucion` de su prioridad. El técnico ve los suyos; el director, todos.
- `RESUELTOS`: tickets en `RESUELTO` que aún no se cierran (técnico: los suyos; director: todos).
- `SIN_ASIGNAR`: tickets en `EN_ESPERA` sin técnico. Solo DIRECTOR.
- `SOLICITUDES`: asignaciones en `PENDIENTE`. Solo DIRECTOR.

Un técnico que pide `SIN_ASIGNAR` o `SOLICITUDES` recibe `E06`. `LIST_TICKET_HISTORIAL` muestra fecha, evento y mensaje (el mensaje dice quién actuó; sin mensaje se muestra "Sistema"). `LIST_AUDITORIA_BOT` lista las conversaciones del bot (las más recientes primero) con su solicitante, estado (`NO_RESUELTO`, `RESUELTO` o `ESCALADO`), cantidad de mensajes y fecha; `VIEW_AUDITORIA_BOT` muestra una conversación completa, con cada mensaje marcado como del solicitante o del bot. La auditoría solo sirve para revisar: una respuesta equivocada se corrige con `INSERT_FAQ` o `UPDATE_FAQ`.

### CU7 Indicadores FRT y MTTR: parámetros

Solo consulta. Los filtros `desde`, `hasta`, `categoria_id` y `prioridad_codigo` son opcionales y valen para los seis comandos; sin fechas se toman los últimos 30 días (un ticket entra por su `fecha_creacion`). Los tiempos salen en horas con un decimal y un usuario sin tickets en el periodo muestra "sin datos", no 0.

| Comando | Obligatorios | Opcionales | Rol |
|---|---|---|---|
| `VIEW_FRT_USUARIO` | — | `usuario_ci:string` + filtros | DIRECTOR cualquiera; TECNICO solo él mismo |
| `LIST_FRT_USUARIO` | — | `usuario_cis:List<string>`, `rol:string` + filtros | DIRECTOR |
| `VIEW_FRT_GENERAL` | — | filtros | DIRECTOR |
| `VIEW_MTTR_USUARIO` | — | `usuario_ci:string` + filtros | DIRECTOR cualquiera; TECNICO solo él mismo |
| `LIST_MTTR_USUARIO` | — | `usuario_cis:List<string>`, `rol:string` + filtros | DIRECTOR |
| `VIEW_MTTR_GENERAL` | — | filtros | DIRECTOR |

Sin `usuario_ci` se mide al remitente. `rol` es `TECNICO` o `DIRECTOR`. El FRT de un usuario cuenta desde que recibió el ticket (su asignación aprobada) hasta la primera respuesta de soporte (`fecha_respuesta`); el FRT general, desde la creación del ticket. El MTTR es (`fecha_resuelto` − asignación) − tiempo en pausa, donde la pausa es el tiempo en `ESPERANDO_POR_CLIENTE` reconstruido con los mensajes (un mensaje de soporte la abre y el siguiente del cliente la cierra). El cumplimiento de SLA es el porcentaje de tickets resueltos con MTTR menor o igual a `sla_horas_resolucion` de su prioridad. Los rankings van del más rápido al más lento, con los "sin datos" al final. Un técnico que consulta a otro usuario recibe `E06`.

### CU8 Reportes: parámetros

Solo consulta y solo DIRECTOR. Sin `desde` y `hasta` se toman los últimos 30 días.

| Comando | Obligatorios | Opcionales | Qué muestra |
|---|---|---|---|
| `LIST_REPORTE_TICKET_USUARIO` | — | `tipo_usuario:string` (`ASIGNADO` o `SOLICITANTE`), `usuario_cis:List<string>` + filtros | Tickets por estado, una fila por usuario |
| `LIST_REPORTE_TICKET_CATEGORIA` | — | `categoria_ids:List<int>` + filtros | Tickets por estado, una fila por categoría |
| `LIST_REPORTE_TICKET_PRIORIDAD` | — | `prioridad_codigos:List<string>` + filtros | Tickets por estado, una fila por prioridad |
| `VIEW_REPORTE_BOT` | — | `desde:fecha`, `hasta:fecha` | Conversaciones resueltas, escaladas y en curso |
| `LIST_REPORTE_CIERRE` | — | `tipo_cierre:string` (`CORRECTO` o `MANUAL`), `tecnico_ci:string`, `pagina:int`, `limite:int` + filtros | Resumen y listado de tickets cerrados |

Los filtros son `desde`, `hasta`, `categoria_id` y `prioridad_codigo`. Un cierre es **correcto** cuando lo hizo el sistema: un ticket que lleva `CIERRE_AUTOMATICO_DIAS` días (3 por defecto) en `RESUELTO` sin respuesta del solicitante se cierra solo (se revisa al arrancar y cada hora). El detalle de cada reporte está en `docs/casos_de_uso/CU08 - Reportes y Estadísticas/CU08.md`.

### CU4 Tickets: parámetros

`INSERT_TICKET` solo lo envía el solicitante (DOCENTE, ESTUDIANTE o VISITANTE): el sistema lo identifica por su correo, toma el cuerpo del correo como descripción y como su primer mensaje, y guarda los adjuntos con ese mensaje. El ticket se asigna solo y queda en `CLIENTE_ESPERANDO_RESPUESTA`; si su última conversación con el bot está en `NO_RESUELTO`, pasa a `ESCALADO`; si no hay conversación o ya terminó, no se cambia nada y el ticket se abre igual. Todo lo demás es del personal de plataforma (DIRECTOR y TECNICO). Los tickets se identifican por su `codigo` (`TCK-` más 7 dígitos).

El correo que recibe el solicitante al abrir el ticket inicia su hilo: el asunto es `[TCK-0000105] <asunto del ticket>` y muestra el estado. Si el solicitante responde a ese correo, el sistema lo reconoce antes de leerlo como comando: guarda su texto (sin el historial citado) y sus adjuntos como un mensaje más del ticket, vuelve el estado a `CLIENTE_ESPERANDO_RESPUESTA` si estaba en `ESPERANDO_POR_CLIENTE` o `RESUELTO` y guarda una notificación para el técnico asignado y los directores, y a cada uno le envía además un correo de aviso aparte (con otro asunto, fuera del hilo del ticket). Un ticket `CERRADO` no cambia y el solicitante recibe un aviso. Un correo es respuesta de un ticket si su `In-Reply-To` o `References` traen el `Message-ID` del hilo o, si no, si el asunto trae el código del ticket y lo escribe su propio solicitante. Lo que no pertenece a ningún ticket se lee como comando y, si tampoco lo es, recibe el error de siempre. El personal de plataforma no responde por este camino sino con comandos.

| Comando | Obligatorios | Opcionales | Rol |
|---|---|---|---|
| `INSERT_TICKET` | `asunto:string`, `prioridad_codigo:string`, `categoria_ids:List<int>` (y el cuerpo del correo) | adjuntos del correo | Solicitante |
| `LIST_TICKET` | — | `estado:string`, `prioridad_codigo:string`, `categoria_id:int`, `tecnico_ci:string`, `solicitante_ci:string`, `desde:fecha`, `hasta:fecha`, `pagina:int`, `limite:int` | DIRECTOR, TECNICO |
| `VIEW_TICKET` | `codigo:string` | — | DIRECTOR, TECNICO |
| `VIEW_ADJUNTO` | `id:int` | — | DIRECTOR, TECNICO |
| `UPDATE_TICKET` | `codigo:string` | `descripcion:string`, `estado:string` (`"RESUELTO"` o `"CERRADO"`; al cerrar se completa también la fecha de resolución si no la tenía) | DIRECTOR; TECNICO solo sus tickets |
| `DELETE_TICKET` | `codigo:string`, `motivo:string` | — | DIRECTOR |
| `LIST_ASIGNACION` | — | `ticket_codigo:string`, `estado:string`, `tipo_origen:string`, `pagina:int`, `limite:int` | DIRECTOR; TECNICO solo sus trámites |
| `VIEW_ASIGNACION` | `id:int` | — | DIRECTOR; TECNICO solo sus trámites |
| `INSERT_ASIGNACION` | `ticket_codigo:string`, `tecnico_ci:string` | `motivo:string` (obligatorio para el técnico) | DIRECTOR asigna; TECNICO solicita sobre un ticket suyo |
| `UPDATE_ASIGNACION` | `id:int`, `estado:string` (`"APROBADA"` o `"RECHAZADA"`) | `motivo_resolucion:string` (obligatorio al rechazar) | DIRECTOR |

`VIEW_TICKET` muestra la ficha del ticket y su línea de tiempo (mensajes, adjuntos con su `id` e historial). El archivo de un adjunto se pide con `VIEW_ADJUNTO[id=...]`: la respuesta lo lleva adjunto, un archivo por correo. Los adjuntos se guardan en la carpeta `PATH_FILE` y cada uno puede pesar hasta `ADJUNTOS_MAX_MB` (10 por defecto).

### CU3 Catálogos: parámetros

`LIST_CATEGORIA` y `LIST_PRIORIDAD` son públicos: los puede enviar cualquiera, incluso sin estar registrado, porque el solicitante necesita los códigos y ids para abrir su ticket. Los otros 13 comandos son solo del DIRECTOR (rol `DIR` interno). DELETE nunca borra: desactiva (`activo = false`). Las categorías y las FAQ se identifican por `id` y las prioridades por `codigo`. En `UPDATE` solo se cambia lo que se envía.

| Comando | Obligatorios | Opcionales |
|---|---|---|
| `LIST_CATEGORIA` | — | `activo:boolean`, `buscar:string`, `pagina:int`, `limite:int` |
| `VIEW_CATEGORIA` | `id:int` | — |
| `INSERT_CATEGORIA` | `nombre:string`, `descripcion:string` | — |
| `UPDATE_CATEGORIA` | `id:int` | `nombre:string`, `descripcion:string`, `activo:boolean` |
| `DELETE_CATEGORIA` | `id:int` | — |
| `LIST_PRIORIDAD` | — | `activo:boolean` |
| `VIEW_PRIORIDAD` | `codigo:string` | — |
| `INSERT_PRIORIDAD` | `codigo:string`, `nombre:string`, `peso_nivel:int`, `sla_horas_resolucion:int` | — |
| `UPDATE_PRIORIDAD` | `codigo:string` | `nombre:string`, `peso_nivel:int`, `sla_horas_resolucion:int`, `activo:boolean` |
| `DELETE_PRIORIDAD` | `codigo:string` | — |
| `LIST_FAQ` | — | `activo:boolean`, `buscar:string`, `pagina:int`, `limite:int` |
| `VIEW_FAQ` | `id:int` | — |
| `INSERT_FAQ` | `pregunta:string`, `respuesta:string` | — |
| `UPDATE_FAQ` | `id:int` | `pregunta:string`, `respuesta:string`, `activo:boolean` |
| `DELETE_FAQ` | `id:int` | — |

El `codigo` de una prioridad va en mayúsculas, sin espacios (letras, números y guion bajo) y no se puede cambiar. `peso_nivel` (1 = más urgente) debe ser distinto entre las prioridades activas. El autor de una FAQ es el remitente de `INSERT_FAQ`. El bot toma los cambios de la FAQ en hasta 5 minutos.

Los parámetros se escriben `clave=valor`; los opcionales se omiten. La sintaxis completa y los tipos están en `docs/comandos_globales.md`. Los demás casos de uso se agregan a medida que se implementan.
