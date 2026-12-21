# Funcionamiento general de la interfaz por correo — Soporte Moodle

Este documento reúne todo lo que el sistema hace con un correo antes y después de ejecutar un comando, sin entrar en los casos de uso. El detalle de cada comando (CU1 a CU7) está en el catálogo de comandos.

El sistema lee el buzón de soporte por POP3 y responde por SMTP, ambos servidores hechos en Java. Cada correo que llega es una de dos cosas: una respuesta del solicitante a un hilo de ticket o un comando escrito en el asunto.

---

## 1. Sintaxis del asunto

### 1.1 Gramática

```
ASUNTO   := "HELP[]" | COMANDO "[" [ PARAM { "," PARAM } ] "]"
COMANDO  := VERBO "_" ENTIDAD
VERBO    := LIST | VIEW | INSERT | UPDATE | DELETE | CREATE
ENTIDAD  := [A-Z]+ { "_" [A-Z]+ }
PARAM    := clave "=" VALOR
VALOR    := INT | DOUBLE | STRING | BOOLEAN | FECHA | LISTA | @cuerpo
```

| Verbo | Qué hace |
|---|---|
| `LIST` | Lista registros de una entidad. |
| `VIEW` | Muestra un registro por su identificador. |
| `INSERT` | Crea un registro. |
| `UPDATE` | Actualiza un registro por su identificador. |
| `DELETE` | Elimina o desactiva un registro. |
| `CREATE` | Solo para conversar con el bot (`CREATE_INTERACCION`): agrega un mensaje y continúa o abre una conversación. |

Reglas:

1. El comando va en mayúsculas; las claves en minúsculas `snake_case`, con el mismo nombre que la columna cuando existe.
2. Los corchetes son obligatorios aunque no haya parámetros: `LIST_CATEGORIA[]`.
3. Los espacios alrededor de `,` y `=` se ignoran fuera de las comillas.
4. Una clave repetida o una clave que el comando no define es un error; no se ignora en silencio.
5. Los parámetros se separan con un tokenizador que respeta comillas y corchetes anidados, no con `split(",")`, porque un texto o una lista pueden contener comas.
6. `HELP[]` es la única excepción a la forma `VERBO_ENTIDAD`.

### 1.2 Tipos de datos

| Tipo | Clase Java | Formato en el asunto | Ejemplo |
|---|---|---|---|
| int | `Integer` | Dígitos, signo opcional | `id=15` |
| double | `Double` | Punto decimal | `factor=4.5` |
| string | `String` | Entre comillas dobles; `\"` y `\\` escapan | `nombre="Error 404"` |
| boolean | `Boolean` | `true` o `false`, sin comillas | `activo=false` |
| fecha | `LocalDate` | `yyyy-MM-dd` sin comillas (ISO-8601) | `desde=2026-12-01` |
| lista | `List<T>` | Corchetes, un solo tipo dentro (int, string o double) | `categoria_ids=[1,3,4]` |

El tipo lo fija el esquema de cada comando, no el valor: el parser reconoce el literal y luego lo compara con el tipo declarado, así que `id="15"` es un error de tipo.

### 1.3 Convenciones comunes

- **Paginación de LIST:** `pagina:int` (por defecto 1), `limite:int` (por defecto 20, máximo 100), `buscar:string`, `activo:boolean`, `orden:string`. Mantienen legible el correo de respuesta.
- **Rangos de fecha:** `desde:fecha` y `hasta:fecha`, ambos inclusivos y con `desde ≤ hasta`.
- **Texto largo:** el valor `@cuerpo`, sin comillas, toma la parte `text/plain` del cuerpo del correo. Se usa para todo texto de más de una frase (`descripcion`, `respuesta`, `cuerpo`, `mensaje`), porque RFC 5322 recomienda asuntos de hasta 78 caracteres por línea y muchos clientes de correo cortan o pliegan los más largos. Ejemplo: `INSERT_FAQ[pregunta="¿Cómo subo una tarea?", respuesta=@cuerpo]`.
- **Decodificación:** antes de parsear, el asunto se decodifica (RFC 2047: las tildes y la ñ llegan como `=?UTF-8?B?…?=`) y se unen sus líneas plegadas.
- **Identificadores:** el ticket se identifica por su `codigo` (`TCK-` más 7 dígitos, por ejemplo `TCK-0000105`) y la prioridad por su `codigo` (por ejemplo `"ALTA"`); los usuarios, por su `ci`; las demás entidades, por su `id`.

---

## 2. Flujo de recepción

Cada correo que llega se clasifica primero como respuesta a un hilo de ticket; solo si no lo es se intenta leer como comando. Así una respuesta del cliente nunca se confunde con un comando mal escrito. Todo correo recibe una salida: se guarda en el hilo de un ticket, ejecuta un comando o vuelve al remitente con su código de error.

```mermaid
flowchart LR
    A[Correo entrante<br/>lector POP3] --> B{¿Responde a<br/>un hilo?}
    B -- sí --> C[Guardar mensaje<br/>y adjuntos] --> D[Cambiar estado<br/>y notificar]
    B -- no --> E{¿El asunto es<br/>un comando?}
    E -- no --> F[Responder error<br/>y ayuda]
    E -- sí --> G{¿Autorizado<br/>y válido?}
    G -- no --> H[Responder error<br/>E01, E03 a E08]
    G -- sí --> I[Ejecutar comando] --> J[Responder resultado]
```

### 2.1 Detección de respuesta a hilo

Antes de leer el asunto como comando, el sistema pregunta a los módulos si el correo responde a un hilo que el sistema inició. Hoy lo hace el módulo de tickets, y solo para correos de un solicitante (el personal de plataforma responde con comandos). Un correo es respuesta a un ticket si se cumple una de estas condiciones, en este orden:

1. `In-Reply-To` o alguno de los `References` coincide con `ticket.correo_hilo`. Vale para cualquier remitente, incluso alguien que no es usuario del sistema (un tercero al que se reenvió el correo).
2. El asunto contiene el código `TCK-\d{7}` de un ticket que existe (por ejemplo, `Re: [TCK-0000105] No puedo subir mi tarea`) y lo escribe el solicitante de ese ticket. Los códigos son consecutivos y fáciles de adivinar, por eso aquí no basta el código.

Si el correo es respuesta, el sistema hace lo siguiente, todo en una sola transacción:

1. Guarda un `ticket_mensaje` con `tipo_emisor = 'CLIENTE'` y `canal_origen = 'EMAIL'`. Usa la parte `text/plain` si existe; si no, el HTML sin etiquetas. Quita el historial citado (las líneas que empiezan con `>` y todo lo que sigue a "El … escribió:", "On … wrote:" o "-----Original Message-----").
2. Busca el usuario por `remitente_correo`; si no lo encuentra, `usuario_ci` queda NULL (un tercero en el hilo).
3. Guarda cada archivo adjunto del correo en la carpeta `PATH_FILE` con un `nombre_almacenado` UUID y lo registra en `ticket_adjuntos`, vinculado al `ticket_mensaje` del paso 1 (RN-18, RN-19). Un archivo mayor que `ADJUNTOS_MAX_MB` responde error y no se guarda nada.
4. Aplica el cambio de estado: `ESPERANDO_POR_CLIENTE` o `RESUELTO` pasan a `CLIENTE_ESPERANDO_RESPUESTA`; `CERRADO` no cambia, el mensaje se guarda igual y el solicitante recibe un aviso de que el ticket está cerrado.
5. Registra el evento en `ticket_historial` solo si el estado cambió (RN-23) y guarda la notificación `RESPUESTA_CLIENTE` o `TICKET_REABIERTO` para el técnico asignado y los directores, a quienes además se les envía un correo de aviso aparte, fuera del hilo del ticket.

Si falla el guardado de un adjunto, no queda un mensaje a medias y los archivos ya escritos se borran.

### 2.2 Detección de comando

Si no es respuesta, el asunto ya decodificado debe ser `HELP[]` o coincidir completo con `^[A-Z]+(_[A-Z]+)+\[.*\]$`. Después se valida en este orden, y el primer fallo corta el proceso y se responde con su código de error:

1. El verbo es LIST, VIEW, INSERT, UPDATE, DELETE o CREATE y el comando existe en el catálogo.
2. El remitente es un usuario activo con un rol autorizado para ese comando.
3. Los parámetros tienen la sintaxis correcta, están todos los obligatorios y cada valor tiene el tipo declarado.
4. Se cumplen las reglas de negocio (unicidad, transiciones de estado, RN-xx).

Los adjuntos de un correo-comando solo se guardan cuando el comando los usa (`INSERT_TICKET` e `INSERT_TICKET_MENSAJE`). Un asunto que no tiene la forma de un comando responde `E01` con la forma esperada (`COMANDO[clave=valor, ...]` o `HELP[]`), y uno con forma de comando que no existe responde `E02` con la indicación de usar `HELP[]`.

---

## 3. Autorización

- El proyecto obtiene el correo de quien envía cada comando o respuesta y lo busca en `usuario.correo`. Para usar cualquier comando, ese usuario debe existir y estar activo (`activo = TRUE`); si no, responde `E06`.
- Los comandos de gestión solo los ejecuta personal de plataforma activo (RN-01), es decir, con `rol.es_interno = TRUE`: un DIRECTOR o un TECNICO según el comando (el catálogo indica cuál). El rol se valida por su código (`DIR`, `TEC`, …) y por su `es_interno`. Las excepciones son `LIST_CATEGORIA` y `LIST_PRIORIDAD`, que son públicos: los puede enviar cualquiera, incluso quien no está registrado.
- Los solicitantes (`rol.es_interno = FALSE`) solo pueden usar `CREATE_INTERACCION`, `VIEW_INTERACCION` e `INSERT_TICKET` (más los dos comandos públicos), y responder el hilo de su ticket; nunca ven el ticket en la web (RN-02).
- Ninguna contraseña viaja en el asunto ni en el cuerpo. Un usuario interno creado por comando queda con la contraseña como cadena vacía.
- En el catálogo, cada comando indica en la columna Rol quién puede ejecutarlo: D = director, T = técnico, "T (propio)" = el técnico solo accede a sus propios datos o a sus tickets asignados.

---

## 4. Respuesta a los comandos

### 4.1 Formato

Todo comando recibe un correo de respuesta (con `In-Reply-To` igual al `Message-ID` del comando, salvo el que inicia el hilo de un ticket):

- **Asunto:** el título de la respuesta, por ejemplo `Mesa de ayuda - Categoría Creada`, o `Mesa de ayuda - Error E06` cuando falla. Nunca es una copia del comando recibido, porque el comando puede traer datos privados. La excepción es el correo que inicia el hilo de un ticket, cuyo asunto es `[TCK-0000105] <asunto del ticket>`.
- **Cuerpo de LIST:** tabla HTML con una fila por registro, más el total y la página (`Página 1 de 4, 73 registros`).
- **Cuerpo de VIEW:** ficha con todos los campos del registro y sus relaciones (por ejemplo, las categorías de un ticket). Cuando hace falta, la ficha va acompañada de una tabla, como la línea de tiempo de un ticket.
- **Cuerpo de INSERT, UPDATE y DELETE:** el registro resultante y su identificador (`id` o `codigo`).
- **Archivos:** las respuestas son texto, salvo `VIEW_ADJUNTO`, que lleva un solo archivo adjunto del ticket (guardado en la carpeta `PATH_FILE`, con tope de tamaño `ADJUNTOS_MAX_MB`). `VIEW_TICKET` solo lista cada adjunto con su `id`, nombre y tamaño; el archivo se pide con `VIEW_ADJUNTO[id=...]`.

### 4.2 Códigos de error

| Código | Significado | Ejemplo |
|---|---|---|
| E01 | Sintaxis inválida del asunto | Falta el corchete de cierre |
| E02 | Comando desconocido | `LIST_CATEGORIAS[]` |
| E03 | Falta un parámetro obligatorio (o el cuerpo del correo cuando es el mensaje) | `VIEW_CATEGORIA[]` |
| E04 | Tipo, longitud o formato de dato incorrecto | `id="uno"` |
| E05 | Parámetro no definido para ese comando | `VIEW_CATEGORIA[id=1, color="rojo"]` |
| E06 | Remitente no registrado, inactivo o no autorizado | Un técnico ejecuta `INSERT_USUARIO` |
| E07 | Registro no encontrado | `VIEW_TICKET[codigo="TCK-9999999"]` |
| E08 | Regla de negocio incumplida (se cita la RN) | Correo duplicado (RN-03) |

### 4.3 Comando de ayuda

`HELP[]` no lleva parámetros y responde con el catálogo completo de comandos, agrupados por caso de uso. Cada comando muestra sus parámetros obligatorios y opcionales con su tipo, el rol que puede usarlo y un ejemplo. Envía todos los comandos del sistema, sin filtrar por el rol del remitente. Si se le envía algún parámetro (por ejemplo, `HELP[nombre="INSERT_TICKET"]`), responde `E05`.

---

## 5. Cola de reintentos de correos salientes

Todo correo que el sistema no logra enviar por un error temporal (respuesta a un comando, correo del ticket o aviso) se guarda en una cola en memoria dentro del proyecto Java, y un hilo la revisa mientras el servidor esté levantado. No se crea ninguna tabla. Un fallo de envío nunca deshace lo que ya se grabó: primero se confirma la transacción y después se envía.

### 5.1 Qué se guarda de cada correo

Cada correo pendiente conserva el `CorreoSaliente` completo, para que el reintento sea idéntico al primer intento:

| Dato | Uso |
|---|---|
| destinatario, asunto y cuerpo | Lo que se envía. |
| `enRespuestaA` | El `Message-ID` al que contesta; `null` si inicia hilo. |
| `idMensaje` | El `Message-ID` propio, cuando debe ser uno conocido de antemano (el hilo de un ticket); se conserva en cada reintento para no romper el hilo. |
| archivos | Los adjuntos, por su ruta en disco. |
| intentos y próximo intento | Cuántas veces se intentó y cuándo toca el siguiente. |

La cola es un `ConcurrentLinkedQueue`, porque la llenan los hilos que atienden correos y la vacía el hilo de reintentos al mismo tiempo.

### 5.2 Funcionamiento

1. Al fallar un envío por un error temporal, el sistema agrega el correo a la cola con `intentos = 1`.
2. Un `ScheduledExecutorService` revisa la cola cada 15 segundos y reintenta los que tienen el próximo intento vencido.
3. Si el servidor acepta el correo, se quita de la cola.
4. Si el error es temporal (códigos 4xx o sin conexión), suma un intento y vuelve a intentar a los 15 segundos; la espera es siempre la misma.
5. Si el error es permanente (códigos 5xx, por ejemplo un buzón que no existe) o llega a 5 intentos, se quita de la cola y se escribe en el log. Todavía no se envía el aviso `CORREO_FALLIDO` a los directores.

Si el servidor se reinicia, los correos que seguían en la cola se pierden; los datos del ticket y de los mensajes no, porque ya están en la base. Como el `Message-ID` del hilo ya está guardado en `ticket.correo_hilo`, las respuestas del solicitante siguen encontrando su ticket aunque el primer correo salga con retraso.

---

## 6. Paquetes de la arquitectura

Los 45 comandos se reparten en tres paquetes. `HELP[]` es transversal y no pertenece a ninguno.

| Paquete | Casos de uso |
|---|---|
| Usuario | CU1. Gestión de usuarios |
| Soporte | CU2. Integración del widget de chat en Moodle · CU3. Lenguaje natural, categorías y base de conocimiento · CU4. Soporte humano, apertura de tickets y asignación · CU5. Notificaciones por correo, respuestas e hilos · CU6. Incidentes, bandejas y auditoría del bot |
| Reporte | CU7. Indicadores y métricas de rendimiento (FRT, MTTR) · CU8. Reportes y estadísticas (por definir) |