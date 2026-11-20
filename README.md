# TecnoWeb Correo - Mesa de Ayuda

Sistema de tickets de soporte controlado por comandos via email.
Recibe correos (POP3), interpreta el comando del **asunto** y responde en HTML (SMTP).

## Requisitos

- Java 21
- PostgreSQL
- Servidor de correo con POP3/SMTP

## Configuracion

Copia `.env.example` a `.env` y completa los valores (ver comentarios en el archivo).
Opcional: `SEED_ADMIN_EMAIL` define el correo del usuario `DIRECTOR` inicial.

## Ejecucion

Ejecutar (compilar primero: `exec:java` solo no copia `persistence.xml`):

```bash
./mvnw compile exec:java
```

Resetear base de datos (borra y recrea el esquema `public`; destructivo, solo pruebas):

```bash
./mvnw compile exec:java -Dexec.mainClass="com.tecnoweb.correo.shared.infra.db.DatabaseCli" -Dexec.args="reset --confirm"
```

Cargar seeders (roles, usuario admin, usuario estudiante de prueba, FAQ; solo inserta lo que falta):

```bash
./mvnw compile exec:java -Dexec.mainClass="com.tecnoweb.correo.shared.infra.db.DatabaseCli" -Dexec.args="seed"
```

Enviar correo de prueba:

```bash
./mvnw compile exec:java -Dexec.args="--test-email tu-correo@ejemplo.com"
```

Construir el JAR:

```bash
./mvnw package
```

Ejecutar el JAR:

```bash
java -jar target/tecnoweb-correo-1.0-SNAPSHOT.jar
```

Las tablas se crean al iniciar (`hibernate.hbm2ddl.auto=update`).

## Arquitectura

```
[Cliente] --correo con comando en el Asunto--> [Servidor de correo]
                                                      | POP3 (polling cada 5 s)
                                                      v
                          Pop3MailListener -> LexicalAnalyzer -> Lexer (parser)
                                                      |
                                    CommandInputValidator (tipos / claves / largos)
                                                      |
                                  Services -> Repositories (JPQL parametrizado) -> PostgreSQL
                                                      |
                                    SMTPService --correo de exito / error--> [Cliente]
```

Paquetes en `src/main/java/com/tecnoweb/correo/`:

- `shared/infra/email`: lectura POP3 (`Pop3MailListener`) y envio SMTP (`SMTPService`).
- `shared/core/command`: analizador (`Lexer`, `PositionalArguments`, `LexicalAnalyzer`).
- `shared/core/validation`: validacion de tipos (`CommandInputValidator`).
- `modules/*`: casos de uso por entidad (usuarios, categorias, prioridades, tickets, FAQ, bot, conversaciones, metricas, reportes).
- `shared/infra/db`: Hibernate/JPA y semillas. `shared/infra/logging`: `access.log` y `error.log`.

## Base de datos

PostgreSQL con 15 tablas, creadas por Hibernate (`hbm2ddl.auto=update`) a partir de las entidades en `shared/infra/db/models`:

- Catalogos: `rol`, `usuario`, `categoria`, `prioridad`.
- Competencias del tecnico (N:M): `usuario_categoria`, `usuario_prioridad`.
- Tickets: `ticket`, `ticket_categoria`, `ticket_mensaje`, `ticket_adjuntos`, `ticket_reasignaciones`.
- Bot y otros: `conversacion`, `mensaje`, `faq`, `notificaciones`.

El diagrama entidad-relacion completo esta en `docs/DATABASE-ANALISIS.md`.

## Sintaxis del comando (Asunto)

El comando va en el Asunto, con parametros **posicionales** o **con nombre**; ambos se validan igual:

```
INSERT_PRIORIDAD["Baja","LOW",1,20]
INSERT_PRIORIDAD[nombre="Baja", codigo="LOW", peso=1, horas=20]
LIST_USUARIO["*"]
```

- Strings entre comillas dobles, UTF-8 y escapes `\"`, `\\`, `\n`, `\r`, `\t`; enteros y booleanos (`true`/`false`) sin comillas; arrays `[1,2]` o `["a","b"]`.
- Se toleran espacios extra y el comando no distingue mayusculas.
- En el modo posicional el orden es el de la firma del comando (ver `HELP[]`); `"*"` solo, o `[]`, significa sin filtro; un valor `""` se toma como no enviado. Mas parametros de los permitidos, falta de comillas o comas sobrantes producen un correo `Error` con el detalle.
- Faltan parametros obligatorios o el tipo no coincide: se responde con el error y la firma esperada.

## Diagrama de flujo del analizador

```mermaid
flowchart TD
    A[Correo recibido por POP3] --> B{Remitente activo en usuario?}
    B -- No, HELP --> H[Enviar ayuda]
    B -- No --> U[Correo de error: no autorizado]
    B -- Si --> C[Lexer.parse del Asunto]
    C -- Sintaxis invalida --> E1[Correo Error + detalle y access.log]
    C -- Valida --> D{Comando existe?}
    D -- No --> E1
    D -- Si --> V[validateSchemaTypes: claves, tipos, largos]
    V -- Invalido --> E2[Correo Error + firma esperada]
    V -- Valido --> X[Service + Repository con consultas parametrizadas]
    X -- Excepcion --> E3[Correo Error y error.log]
    X -- OK --> S[Correo de exito con resultados y access.log]
```

## Logs

Ademas de la consola, la app escribe dos archivos en `logs/` (carpeta configurable con `APP_LOG_DIR` en `.env`):

- `logs/access.log`: correos recibidos y procesados, comandos ejecutados, rechazos (remitente no autorizado, sintaxis invalida) y advertencias.
- `logs/error.log`: excepciones capturadas, con su stack trace.

Cada linea lleva fecha y hora: `2026-11-19 14:32:10.123 [INFO] ANALYZER - Executed command LIST_TICKET for ...`. Al llegar a 5 MB cada archivo pasa a `<nombre>.1` y se crea uno nuevo. No se registran contenidos de mensajes ni claves.

## Seguridad

Antes de ejecutar un comando se valida que el remitente exista y este activo en la tabla `usuario`. Si no, se responde con error de autorizacion.

Excepcion: `HELP[]` esta abierto a cualquier correo. Para usar el bot y abrir tickets, un usuario activo debe registrarte antes con `INSERT_USUARIO` (para `INSERT_TICKET` el rol debe ser `DOCENTE`, `ESTUDIANTE` o `VISITANTE`).

Roles: `DIRECTOR`, `TECNICO` (internos) y `DOCENTE`, `ESTUDIANTE`, `VISITANTE` (solicitantes).

## Comandos por email

Se envian en el **Asunto**. Formato: `COMANDO[param=valor, ...]`.
Tipos: `string` entre comillas (`"..."`), `int` sin comillas, `boolean` (`true`/`false`) y arreglos (`[1,2,3]`).
Envia `HELP[]` para ver la guia completa.
Un parametro enviado vacio (`clave=` o `clave=""`) se trata como no enviado: en los opcionales no da error y en los requeridos se informa que falta.

### General

Muestra la guia de comandos.

```text
HELP[]
```

### Tickets

Lista los tickets registrados con su codigo, solicitante, tecnico, prioridad, categorias, asunto, estado y fechas.

```text
LIST_TICKET[]
```

Detalle de un ticket y sus mensajes paginados (`page` defecto 1, `limit` defecto 10, max 50).

```text
SHOW_TICKET[id=1, page=1, limit=10]
```

Abre un ticket para el remitente (debe tener rol externo `es_interno=false`), asigna al primer `DIRECTOR` o `TECNICO` competente, abre el hilo de correo compartido y vincula automaticamente la ultima conversacion del bot si existe (`conversacion` opcional; acepta `categoria` o `categorias` como arreglo `int[]`).

```text
INSERT_TICKET[asunto="No puedo entrar al aula", descripcion="Al ingresar me aparece un error de acceso", categoria=[1,2], prioridad=1]
```

Responde un ticket como soporte (`DIRECTOR` o `TECNICO` asignado), cambia el estado a `ESPERANDO_POR_CLIENTE`, registra el mensaje y responde en el hilo de correo del solicitante (`response` hasta 2000 caracteres).

```text
TICKET_RESPONSE[id=1, response="Ya revisamos el laboratorio, por favor verifica el acceso."]
```

Marca un ticket como `RESUELTO` y registra `fecha_resuelto` (solo usuarios internos `es_interno=true`).

```text
RESOLVER_TICKET[id=1]
```

Cierra definitivamente un ticket (`CERRADO`) y registra `fecha_cierre` (solo usuarios internos `es_interno=true`).

```text
CERRAR_TICKET[id=1]
```

### Asignaciones y reasignaciones de tickets

Solicita la reasignacion de un ticket a otro tecnico (solo el `TECNICO` actualmente asignado al ticket). Crea un tramite `SOLICITUD_TECNICO` en estado `PENDIENTE` y notifica a los `DIRECTOR` activos.

```text
SOLICITAR_REASIGNACION[ticket=1, tecnico=3, motivo="Requiere especialista en redes"]
```

Asigna o reasigna directamente un ticket a un tecnico (solo `DIRECTOR`). Crea un tramite `ASIGNACION_DIRECTA` en estado `APROBADA`, actualiza el tecnico asignado de inmediato y notifica a los tecnicos involucrados (`motivo` opcional).

```text
ASIGNAR_TICKET[ticket=1, tecnico=3, motivo="Redistribucion de carga"]
```

Aprueba (`aprobada=true`) o rechaza (`aprobada=false`) una solicitud pendiente de reasignacion (solo `DIRECTOR`, `motivo` opcional). Si se aprueba, reasigna el ticket al tecnico propuesto.

```text
RESOLVER_REASIGNACION[id=5, aprobada=true, motivo="Aprobado por especialidad"]
```

Lista los tramites de asignacion/reasignacion (solo roles internos: `DIRECTOR` ve todos; `TECNICO` solo donde participa). Filtros opcionales: `estado="PENDIENTE"|"APROBADA"|"RECHAZADA"` y `ticket=1`.

```text
LIST_ASIGNACION[]
```

```text
LIST_ASIGNACION[estado="PENDIENTE", ticket=1]
```

### Bot de ayuda

Pregunta al bot. `nueva=true` inicia una conversacion; `nueva=false` continua la ultima. El bot conversa con un LLM (API de Groq, ver `GROQ_API_KEY` en `.env.example`) que usa solo la tabla `faq` como conocimiento y recuerda los ultimos 3 mensajes. Si no puede ayudar, sugiere `INSERT_TICKET`. Sin `GROQ_API_KEY` responde con un mensaje fijo. Solo atiende temas de la mesa de ayuda, responde corto y admite hasta 20 consultas por hora por usuario. Para que recuerde la conversacion usa `nueva=false` (con `nueva=true` cada mensaje empieza de cero). Privacidad: la pregunta, el historial reciente y las FAQ se envian a Groq.

```text
BOT_PREGUNTAR[nueva=true, texto="Olvide mi contrasena"]
```

Continuar la ultima conversacion:

```text
BOT_PREGUNTAR[nueva=false, texto="Sigo sin poder entrar"]
```

Marcar tu ultima conversacion como resuelta por el bot:

```text
BOT_RESUELTO[]
```

Abrir un ticket si el bot no resolvio tu problema (se vincula tu ultima conversacion si existe):

```text
INSERT_TICKET[asunto="No puedo entrar al aula", descripcion="Al ingresar me aparece un error de acceso", categoria=[1,2], prioridad=1]
```

### Conversaciones y auditoria del bot

Bandeja de conversaciones con el bot. Los roles internos ven todas; el resto solo las suyas. Filtros opcionales: `resuelto=true|false` y `ticket=true|false`.

```text
LIST_CONVERSACION[]
```

Solo las conversaciones que el bot resolvio:

```text
LIST_CONVERSACION[resuelto=true]
```

Resumen de resoluciones del bot (total, resueltas por el bot, escaladas a ticket, abiertas y tasa de resolucion). Solo roles internos.

```text
AUDITAR_BOT[]
```

### Resolver y cerrar tickets

Solo `DIRECTOR` y `TECNICO`. `RESOLVER_TICKET` registra `fecha_resuelto` (base del MTTR) y `CERRAR_TICKET` registra `fecha_cierre`.

```text
RESOLVER_TICKET[id=1]
CERRAR_TICKET[id=1]
```

### Indicadores de rendimiento (CU7)

Solo roles internos. Todos aceptan el filtro opcional `desde` / `hasta` (`"yyyy-MM-dd"`, sobre la fecha de creacion del ticket).

- **FRT** (First Response Time): `fecha_respuesta - fecha_creacion` de la primera respuesta de soporte.
- **MTTR** (Mean Time To Resolution): `fecha_resuelto - fecha_creacion` (si se cerro sin resolver, usa `fecha_cierre`).

```text
METRICAS_FRT[desde="2026-01-01", hasta="2026-01-31"]
METRICAS_MTTR[]
```

### Reportes y estadisticas (CU8)

Solo roles internos. `agrupar`: `"estado"` (defecto), `"prioridad"`, `"categoria"` o `"tecnico"`.

```text
REPORTE_TICKETS[agrupar="prioridad", desde="2026-01-01", hasta="2026-01-31"]
```

### FAQ (solo roles internos)

Preguntas frecuentes que usa el bot. Lista las FAQ (filtros: `activo=true|false`, `todos=true`).

```text
LIST_FAQ[]
```

Muestra una FAQ.

```text
SHOW_FAQ[id=1]
```

Crea una FAQ (`pregunta` unica; `pregunta` y `respuesta` hasta 255 caracteres).

```text
INSERT_FAQ[pregunta="Olvide mi contrasena", respuesta="Pulsa 'Olvide mi contrasena' en la plataforma."]
```

Actualiza una FAQ.

```text
UPDATE_FAQ[id=1, pregunta="Olvide mi contrasena", respuesta="Nueva respuesta", activo=true]
```

Desactiva una FAQ (el bot deja de usarla).

```text
DELETE_FAQ[id=1]
```

### Roles

Lista roles; filtro opcional `es_interno`.

```text
LIST_ROLES[es_interno=true]
```

### Usuarios

Lista usuarios activos (filtros: `activo=true|false`, `todos=true`).

```text
LIST_USUARIO[]
```

Muestra un usuario.

```text
SHOW_USUARIO[id=1]
```

Crea un usuario (`moodle_user_id`, `categoria` y `prioridad` son opcionales).

```text
INSERT_USUARIO[nombre="Carlos", apellido="Rojas", correo="carlos@uagrm.edu.bo", sesion=true, rol="TECNICO", moodle_user_id=101, categoria=[1,2], prioridad=[1,2]]
```

Actualiza un usuario.

```text
UPDATE_USUARIO[id=1, nombre="Carlos", apellido="Rojas", correo="carlos@uagrm.edu.bo", sesion=false, rol="TECNICO", categoria=[1], prioridad=[1,2], activo=true]
```

Desactiva un usuario (borrado logico).

```text
DELETE_USUARIO[id=1]
```

### Categorias

Lista categorias activas (mismos filtros que usuarios).

```text
LIST_CATEGORIA[]
```

Muestra una categoria.

```text
SHOW_CATEGORIA[id=1]
```

Crea una categoria (`descripcion` opcional).

```text
INSERT_CATEGORIA[nombre="Subir examenes", descripcion="Problemas para subir examenes"]
```

Actualiza una categoria.

```text
UPDATE_CATEGORIA[id=1, nombre="Acceso Moodle", descripcion="Problemas de matricula", activo=true]
```

Desactiva una categoria.

```text
DELETE_CATEGORIA[id=1]
```

### Prioridades

Lista prioridades activas (mismos filtros que usuarios).

```text
LIST_PRIORIDAD[]
```

Muestra una prioridad.

```text
SHOW_PRIORIDAD[id=1]
```

Crea una prioridad (`codigo` unico).

```text
INSERT_PRIORIDAD[nombre="Baja", codigo="LOW", peso=1, horas=20]
```

Actualiza una prioridad.

```text
UPDATE_PRIORIDAD[id=1, nombre="Alta Urgencia", codigo="ALTA", peso=2, horas=4, activo=true]
```

Desactiva una prioridad.

```text
DELETE_PRIORIDAD[id=1]
```

## Tickets por correo

Al abrirse un ticket, el sistema envia un correo con asunto `CODIGO:asunto`. Responder a ese hilo agrega el mensaje al ticket.

## Notas

- POP3 funciona por polling (cada 5 s), no por push.
- SMTP puede requerir auth, whitelist o relay permitido segun el proveedor.
- Documentacion de diseno en `docs/`.
