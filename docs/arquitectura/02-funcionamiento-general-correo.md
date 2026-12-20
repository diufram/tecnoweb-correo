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
| double | `Double` | Punto decimal | `sla_horas_resolucion=4.5` |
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
- **Identificadores:** el ticket se identifica por su `codigo` (`TCK-` más 7 dígitos, por ejemplo `TCK-0000105`) y la prioridad por su `codigo` (por ejemplo `"ALTA"`); las demás entidades, por su `id`.

---

## 2. Flujo de recepción

Cada correo que llega se clasifica primero como respuesta a un hilo de ticket; solo si no lo es se intenta leer como comando. Así una respuesta del cliente nunca se confunde con un comando mal escrito. Todo correo recibe una salida: se guarda en el hilo de un ticket, ejecuta un comando o vuelve al remitente con su código de error.

```mermaid
flowchart LR
    A[Correo entrante<br/>lector POP3] --> B{¿Responde a<br/>un hilo?}
    B -- sí --> C[Guardar mensaje<br/>y adjuntos] --> D[Cambiar estado<br/>y notificar]
    B -- no --> E{¿El asunto es<br/>un comando?}
    E -- no --> F[Responder E02<br/>y ayuda]
    E -- sí --> G{¿Autorizado<br/>y válido?}
    G -- no --> H[Responder error<br/>E01, E03 a E08]
    G -- sí --> I[Ejecutar comando] --> J[Responder resultado]
```

### 2.1 Detección de respuesta a hilo

Un correo es respuesta a un ticket si se cumple al menos una de estas condiciones, en este orden:

1. `In-Reply-To` o alguno de los `References` coincide con `ticket.correo_hilo`.
2. El asunto contiene un código de ticket existente con el patrón `TCK-\d{7}` (por ejemplo, `Re: [TCK-0000105] No puedo subir mi tarea`).

Si el correo es respuesta, el sistema hace lo siguiente:

1. Guarda un `ticket_mensaje` con `tipo_emisor = 'CLIENTE'` y `canal_origen = 'EMAIL'`. Usa la parte `text/plain` si existe; si no, la HTML sanitizada. Quita el historial citado (líneas que empiezan con `>` y el bloque desde "El … escribió:").
2. Busca el usuario por `remitente_correo`; si no lo encuentra, `usuario_id` queda NULL (un tercero en el hilo).
3. Recorre las partes MIME con `Content-Disposition: attachment` (y las imágenes `inline` con nombre) y guarda cada una en `ticket_adjuntos`: archivo con `nombre_almacenado` UUID en `ruta_almacenado`, `nombre_original` del correo y vínculo al `ticket_mensaje` del paso 1 (RN-18, RN-19).
4. Aplica el cambio de estado: `ESPERANDO_POR_CLIENTE` o `RESUELTO` pasan a `CLIENTE_ESPERANDO_RESPUESTA`; `CERRADO` no cambia y recibe la respuesta automática de ticket cerrado.
5. Registra el evento en `ticket_historial` solo si el estado cambió (RN-23) y envía la notificación `RESPUESTA_CLIENTE` o `TICKET_REABIERTO` al técnico asignado.

Todo esto va en una sola transacción: si falla el guardado de un adjunto, no queda un mensaje a medias.

### 2.2 Detección de comando

Si no es respuesta, el asunto ya decodificado debe ser `HELP[]` o coincidir completo con `^[A-Z]+(_[A-Z]+)+\[.*\]$`. Después se valida en este orden, y el primer fallo corta el proceso y se responde con su código de error:

1. El verbo es LIST, VIEW, INSERT, UPDATE, DELETE o CREATE y el comando existe en el catálogo.
2. El remitente es un usuario activo con un rol autorizado para ese comando.
3. Los parámetros tienen la sintaxis correcta, están todos los obligatorios y cada valor tiene el tipo declarado.
4. Se cumplen las reglas de negocio (unicidad, transiciones de estado, RN-xx).

Los adjuntos de un correo-comando solo se guardan cuando el comando los usa (por ejemplo, `INSERT_TICKET_MENSAJE`). Un correo que no es respuesta ni comando recibe una respuesta con el error `E02` y la indicación de usar `HELP[]`.

---

## 3. Autorización

- El proyecto obtiene el correo de quien envía cada comando o respuesta y lo busca en `usuario.correo`. Para usar cualquier comando, ese usuario debe existir y estar activo (`activo = TRUE`); si no, responde `E06`.
- Los comandos de gestión solo los ejecuta un DIRECTOR o un TECNICO activo (RN-01), es decir, con `rol.es_interno = TRUE`.
- Los solicitantes (`rol.es_interno = FALSE`) solo pueden usar `CREATE_INTERACCION`, `VIEW_INTERACCION` e `INSERT_TICKET`, y responder el hilo de su ticket; nunca ven el ticket en la web (RN-02).
- Ninguna contraseña viaja en el asunto ni en el cuerpo. Un usuario interno creado por comando queda con la contraseña como cadena vacía.
- En el catálogo, cada comando indica en la columna Rol quién puede ejecutarlo: D = director, T = técnico, "T (propio)" = el técnico solo accede a sus propios datos o a sus tickets asignados.

---

## 4. Respuesta a los comandos

### 4.1 Formato

Todo comando recibe un correo de respuesta en el mismo hilo (`In-Reply-To` con el `Message-ID` del comando):

- **Asunto:** `RE: <COMANDO> - OK` o `RE: <COMANDO> - ERROR <código>`.
- **Cuerpo de LIST:** tabla HTML con una fila por registro, más el total y la página (`Página 1 de 4, 73 registros`).
- **Cuerpo de VIEW:** ficha con todos los campos del registro y sus relaciones (por ejemplo, las categorías de un ticket).
- **Cuerpo de INSERT, UPDATE y DELETE:** el registro resultante y su identificador (`id` o `codigo`).
- **Archivos:** ningún correo de salida lleva adjuntos; todas las respuestas son texto. Cada archivo guardado en `ticket_adjuntos` se muestra como un enlace a un endpoint de descarga del backend Spring Boot, por ejemplo `GET /api/adjuntos/{nombre_almacenado}`. Como `nombre_almacenado` es un UUID, el enlace no se puede adivinar.

### 4.2 Códigos de error

| Código | Significado | Ejemplo |
|---|---|---|
| E01 | Sintaxis inválida del asunto | Falta el corchete de cierre |
| E02 | Comando desconocido o correo no reconocido | `LIST_CATEGORIAS[]` |
| E03 | Falta un parámetro obligatorio | `VIEW_CATEGORIA[]` |
| E04 | Tipo de dato incorrecto | `id="uno"` |
| E05 | Parámetro no definido para ese comando | `VIEW_CATEGORIA[id=1, color="rojo"]` |
| E06 | Remitente no registrado, inactivo o no autorizado | Un técnico ejecuta `INSERT_USUARIO` |
| E07 | Registro no encontrado | `VIEW_TICKET[codigo="TCK-9999999"]` |
| E08 | Regla de negocio incumplida (se cita la RN) | Correo duplicado (RN-03) |

### 4.3 Comando de ayuda

`HELP[]` no lleva parámetros y responde con el catálogo completo de comandos, agrupados por caso de uso. Cada comando muestra sus parámetros obligatorios y opcionales con su tipo, el rol que puede usarlo y un ejemplo. Envía todos los comandos del sistema, sin filtrar por el rol del remitente. Si se le envía algún parámetro (por ejemplo, `HELP[nombre="INSERT_TICKET"]`), responde `E05`.

---

## 5. Cola de reintentos de correos salientes

Todo correo que el sistema no logra enviar (respuesta a un comando, correo del ticket o aviso al solicitante) se guarda en una lista en memoria dentro del proyecto Java, y un hilo lo reintenta mientras el servidor esté levantado. No se crea ninguna tabla. Un fallo de envío nunca deshace lo que ya se grabó: primero se confirma la transacción y después se envía.

### 5.1 Objeto `CorreoPendiente`

| Atributo | Tipo Java | Uso |
|---|---|---|
| `destinatario` | `String` | Dirección a la que va el correo. |
| `asunto` | `String` | Asunto ya armado, con el `codigo` del ticket si corresponde. |
| `cuerpo` | `String` | Cuerpo del correo. |
| `messageId` | `String` | `Message-ID` generado antes del primer intento; se conserva en cada reintento para no romper el hilo. |
| `inReplyTo` | `String` | `ticket.correo_hilo` o el `Message-ID` del comando al que responde; `null` si inicia hilo. |
| `intentos` | `int` | Intentos realizados. |
| `proximoIntento` | `LocalDateTime` | Cuándo toca el siguiente intento. |
| `ultimoError` | `String` | Respuesta del servidor SMTP o excepción del último intento. |

La lista es un `ConcurrentLinkedQueue<CorreoPendiente>` (o una `List` sincronizada), porque la llenan los hilos que atienden correos y la vacía el hilo de reintentos al mismo tiempo.

### 5.2 Funcionamiento

1. Al fallar un envío, el sistema crea el `CorreoPendiente` con `intentos = 1` y lo agrega a la lista.
2. Un `ScheduledExecutorService` revisa la lista cada 15 segundos y reintenta los que tienen `proximoIntento` vencido.
3. Si el servidor SMTP acepta el correo (respuesta 250), se quita de la lista.
4. Si el error es temporal (códigos 4xx o sin conexión), suma un intento y lo vuelve a intentar a los 15 segundos; la espera es siempre la misma, no aumenta con los errores.
5. Si el error es permanente (códigos 5xx, por ejemplo un buzón que no existe) o llega a 5 intentos, se quita de la lista, se escribe en el log del servidor y se envía la notificación interna `CORREO_FALLIDO` a los directores.

Si el servidor se reinicia, los correos que seguían en la lista se pierden; los datos del ticket y de los mensajes no, porque ya están en la base. Como `messageId` ya está guardado en `ticket.correo_hilo`, las respuestas del solicitante siguen encontrando su ticket aunque el primer correo salga con retraso.

---

## 6. Paquetes de la arquitectura

Los 45 comandos se reparten en tres paquetes. `HELP[]` es transversal y no pertenece a ninguno.

| Paquete | Casos de uso |
|---|---|
| Usuario | CU1. Gestión de usuarios |
| Soporte | CU2. Integración del widget de chat en Moodle · CU3. Lenguaje natural, categorías y base de conocimiento · CU4. Soporte humano, apertura de tickets y asignación · CU5. Notificaciones por correo, respuestas e hilos · CU6. Incidentes, bandejas y auditoría del bot |
| Reporte | CU7. Indicadores y métricas de rendimiento (FRT, MTTR) · CU8. Reportes y estadísticas (por definir) |