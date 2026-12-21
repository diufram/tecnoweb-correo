# Catálogo preliminar de comandos por correo — Soporte Moodle

Dec 20, 2026 · @Hello

## Análisis general y sintaxis

Los casos de uso CU1 a CU7 usan los cinco verbos definidos (LIST, VIEW, INSERT, UPDATE, DELETE), más CREATE para conversar con el bot: este catálogo propone 45 comandos sobre las tablas actuales, más el comando de ayuda HELP\[\]. Los cambios de estado del ticket no se editan libremente: el backend los valida contra las transiciones permitidas (RN-20).

### Gramática del asunto

```
ASUNTO   := "HELP[]" | COMANDO "[" [ PARAM { "," PARAM } ] "]"
COMANDO  := VERBO "_" ENTIDAD
VERBO    := LIST | VIEW | INSERT | UPDATE | DELETE | CREATE
ENTIDAD  := [A-Z]+ { "_" [A-Z]+ }
PARAM    := clave "=" VALOR
VALOR    := INT | DOUBLE | STRING | BOOLEAN | FECHA | LISTA | @cuerpo
```

1. El comando va en mayúsculas; las claves en minúsculas `snake_case`, con el mismo nombre que la columna cuando existe.
2. Los corchetes son obligatorios aunque no haya parámetros: `LIST_CATEGORIA[]`.
3. Los espacios alrededor de `,` y `=` se ignoran fuera de las comillas.
4. Una clave repetida o una clave que el comando no define es un error; no se ignora en silencio.
5. Los parámetros se separan con un tokenizador que respeta comillas y corchetes anidados, no con `split(",")`, porque un texto o una lista pueden contener comas.

### Tipos de datos

| Tipo | Clase Java | Formato en el asunto | Ejemplo |
| --- | --- | --- | --- |
| int | `Integer` | Dígitos, signo opcional | `id=15` |
| double | `Double` | Punto decimal | `sla_horas_resolucion=4.5` |
| string | `String` | Entre comillas dobles; `\"` y `\\` escapan | `nombre="Error 404"` |
| boolean | `Boolean` | `true` o `false`, sin comillas | `activo=false` |
| fecha | `LocalDate` | `yyyy-MM-dd` sin comillas (ISO-8601) | `desde=2026-12-01` |
| lista | `List<T>` | Corchetes, un solo tipo dentro (int, string o double) | `categoria_ids=[1,3,4]` |

El tipo lo fija el esquema de cada comando, no el valor: el parser reconoce el literal y luego lo compara con el tipo declarado, así que `id="15"` es un error de tipo.

### Convenciones comunes

- **Paginación de LIST:** `pagina:int` (por defecto 1), `limite:int` (por defecto 20, máximo 100), `buscar:string`, `activo:boolean`, `orden:string`. Mantienen legible el correo de respuesta.
- **Rangos de fecha:** `desde:fecha` y `hasta:fecha`, ambos inclusivos y con `desde ≤ hasta`.
- **Texto largo:** el valor `@cuerpo`, sin comillas, toma la parte `text/plain` del cuerpo del correo. Se usa para todo texto de más de una frase (`descripcion`, `respuesta`, `cuerpo`, `mensaje`), porque RFC 5322 recomienda asuntos de hasta 78 caracteres por línea y muchos clientes de correo cortan o pliegan los más largos. Ejemplo: `INSERT_FAQ[pregunta="¿Cómo subo una tarea?", respuesta=@cuerpo]`.
- **Decodificación:** antes de parsear, el asunto se decodifica (RFC 2047: las tildes y la ñ llegan como `=?UTF-8?B?…?=`) y se unen sus líneas plegadas.

Notación de las tablas siguientes: `clave:tipo`. Rol D = director, T = técnico. Si un comando no tiene parámetros opcionales, la celda queda con un guion.

## Flujo de recepción: respuesta a hilo o comando

Cada correo que llega al buzón de soporte se clasifica primero como respuesta a un hilo de ticket; solo si no lo es se intenta leer como comando. Así una respuesta del cliente nunca se confunde con un comando mal escrito.

*Diagram: Cada correo se revisa primero como respuesta a un hilo (flujo de recepción · 3 decisiones)*

Todo correo recibe una salida: se guarda en el hilo de un ticket, ejecuta un comando o vuelve al remitente con su código de error.

### Detección de respuesta a hilo

Un correo es respuesta a un ticket si se cumple al menos una de estas condiciones, en este orden:

1. `In-Reply-To` o alguno de los `References` coincide con `ticket.correo_hilo`.
2. El asunto contiene un código de ticket existente con el patrón `TCK-\d{7}` (por ejemplo, `Re: [TCK-0000105] No puedo subir mi tarea`).

Si el correo es respuesta, el sistema hace lo siguiente:

1. Guarda un `ticket_mensaje` con `tipo_emisor = 'CLIENTE'` y `canal_origen = 'EMAIL'`. Usa la parte `text/plain` si existe; si no, la HTML sanitizada. Quita el historial citado (líneas que empiezan con `>` y el bloque desde “El … escribió:”).
2. Busca el usuario por `remitente_correo`; si no lo encuentra, `usuario_id` queda NULL (un tercero en el hilo).
3. Recorre las partes MIME con `Content-Disposition: attachment` (y las imágenes `inline` con nombre) y guarda cada una en `ticket_adjuntos`: archivo con `nombre_almacenado` UUID en `ruta_almacenado`, `nombre_original` del correo y vínculo al `ticket_mensaje` del paso 1 (RN-18, RN-19).
4. Aplica el cambio de estado de la sección 6.3 de la lógica de la BD: `ESPERANDO_POR_CLIENTE` o `RESUELTO` pasan a `CLIENTE_ESPERANDO_RESPUESTA`; `CERRADO` no cambia y recibe la respuesta automática de ticket cerrado.
5. Registra el evento en `ticket_historial` solo si el estado cambió (RN-23) y envía la notificación `RESPUESTA_CLIENTE` o `TICKET_REABIERTO` al técnico asignado.

Todo esto va en una sola transacción: si falla el guardado de un adjunto, no queda un mensaje a medias.

### Detección de comando

Si no es respuesta, el asunto ya decodificado debe ser HELP\[\] o coincidir completo con `^[A-Z]+(_[A-Z]+)+\[.*\]$`. Después se valida en este orden, y el primer fallo corta el proceso y se responde con su código de error (sección siguiente):

1. El verbo es LIST, VIEW, INSERT, UPDATE, DELETE o CREATE y el comando existe en el catálogo.
2. El remitente es un usuario activo con un rol autorizado para ese comando.
3. Los parámetros tienen la sintaxis correcta, están todos los obligatorios y cada valor tiene el tipo declarado.
4. Se cumplen las reglas de negocio (unicidad, transiciones de estado, RN-xx).

Los adjuntos de un correo-comando solo se guardan cuando el comando los usa (por ejemplo, `INSERT_TICKET_MENSAJE`). Un correo que no es respuesta ni comando recibe una respuesta con el error `E02` y la indicación de usar `HELP[]`.

## Autorización, respuestas y ayuda

Los comandos de gestión solo los ejecuta un DIRECTOR o un TECNICO activo (RN-01). Los solicitantes (`rol.es_interno = FALSE`) solo pueden usar `CREATE_INTERACCION` y `VIEW_INTERACCION` (CU2) e INSERT\_TICKET (CU4), y responder el hilo de su ticket; nunca ven el ticket en la web (RN-02).

### Autorización del remitente

- El proyecto obtiene el correo de quien envía cada comando o respuesta y lo busca en `usuario.correo`. Para usar cualquier comando, ese usuario debe existir y estar activo (`activo = TRUE`); si no, responde `E06`. Los comandos de gestión exigen además `rol.es_interno = TRUE`.
- Ninguna contraseña viaja en el asunto ni en el cuerpo. Un usuario interno creado por comando queda con la contraseña como cadena vacía.
- Cada comando de las tablas siguientes indica en la columna Rol quién puede ejecutarlo. “T (propio)” significa que el técnico solo accede a sus propios datos o a sus tickets asignados.

### Formato de la respuesta

Todo comando recibe un correo de respuesta en el mismo hilo (`In-Reply-To` con el `Message-ID` del comando):

- **Asunto:** `RE: <COMANDO> - OK` o `RE: <COMANDO> - ERROR <código>`.
- **Cuerpo de LIST:** tabla HTML con una fila por registro, más el total y la página (`Página 1 de 4, 73 registros`).
- **Cuerpo de VIEW:** ficha con todos los campos del registro y sus relaciones (por ejemplo, las categorías de un ticket).
- **Cuerpo de INSERT, UPDATE y DELETE:** el registro resultante y su `id` (o el `codigo`, en un ticket).
- **Archivos:** ningún correo de salida lleva adjuntos; todas las respuestas son texto. Cada archivo guardado en ticket\_adjuntos se muestra como un enlace a un endpoint de descarga del backend Spring Boot, por ejemplo GET /api/adjuntos/{nombre\_almacenado}. Como nombre\_almacenado es un UUID, el enlace no se puede adivinar.

### Códigos de error

| Código | Significado | Ejemplo |
| --- | --- | --- |
| E01 | Sintaxis inválida del asunto | Falta el corchete de cierre |
| E02 | Comando desconocido o correo no reconocido | `LIST_CATEGORIAS[]` |
| E03 | Falta un parámetro obligatorio | `VIEW_CATEGORIA[]` |
| E04 | Tipo de dato incorrecto | `id="uno"` |
| E05 | Parámetro no definido para ese comando | `VIEW_CATEGORIA[id=1, color="rojo"]` |
| E06 | Remitente no autorizado | Un técnico ejecuta `INSERT_USUARIO` |
| E07 | Registro no encontrado | `VIEW_TICKET[id=9999]` |
| E08 | Regla de negocio incumplida (se cita la RN) | Correo duplicado (RN-03) |

### Comando de ayuda

`HELP[]` no lleva parámetros y responde con el catálogo completo de comandos, agrupados por caso de uso. Cada comando muestra sus parámetros obligatorios y opcionales con su tipo, el rol que puede usarlo y un ejemplo.

| Comando | Obligatorios | Opcionales | Rol | Qué hace |
| --- | --- | --- | --- | --- |
| `HELP[]` | — | — | D, T | Envía todos los comandos del sistema, sin filtrar por el rol del remitente. |

`HELP` es la única excepción a la forma `VERBO_ENTIDAD`. Si se le envía algún parámetro (por ejemplo, `HELP[nombre="INSERT_TICKET"]`), responde `E05`.

## Cola de reintentos de correos salientes

Todo correo que el sistema no logra enviar (respuesta a un comando, correo del ticket o aviso al solicitante) se guarda en una lista en memoria dentro del proyecto Java, y un hilo lo reintenta mientras el servidor esté levantado. No se crea ninguna tabla. Un fallo de envío nunca deshace lo que ya se grabó: primero se confirma la transacción y después se envía.

### Objeto `CorreoPendiente`

| Atributo | Tipo Java | Uso |
| --- | --- | --- |
| `destinatario` | `String` | Dirección a la que va el correo. |
| `asunto` | `String` | Asunto ya armado, con el `codigo` del ticket si corresponde. |
| `cuerpo` | `String` | Cuerpo del correo. |
| `messageId` | `String` | `Message-ID` generado antes del primer intento; se conserva en cada reintento para no romper el hilo. |
| `inReplyTo` | `String` | `ticket.correo_hilo` o el `Message-ID` del comando al que responde; `null` si inicia hilo. |
| `intentos` | `int` | Intentos realizados. |
| `proximoIntento` | `LocalDateTime` | Cuándo toca el siguiente intento. |
| `ultimoError` | `String` | Respuesta del servidor SMTP o excepción del último intento. |

La lista es un `ConcurrentLinkedQueue<CorreoPendiente>` (o una `List` sincronizada), porque la llenan los hilos que atienden correos y la vacía el hilo de reintentos al mismo tiempo.

### Funcionamiento

1. Al fallar un envío, el sistema crea el `CorreoPendiente` con `intentos = 1` y lo agrega a la lista.
2. Un `ScheduledExecutorService` revisa la lista cada 15 segundos y reintenta los que tienen `proximoIntento` vencido.
3. Si el servidor SMTP acepta el correo (respuesta 250), se quita de la lista.
4. Si el error es temporal (códigos 4xx o sin conexión), suma un intento y lo vuelve a intentar a los 15 segundos; la espera es siempre la misma, no aumenta con los errores.
5. Si el error es permanente (códigos 5xx, por ejemplo un buzón que no existe) o llega a 5 intentos, se quita de la lista, se escribe en el log del servidor y se envía la notificación interna `CORREO_FALLIDO` a los directores.

Si el servidor se reinicia, los correos que seguían en la lista se pierden; los datos del ticket y de los mensajes no, porque ya están en la base. Como `messageId` ya está guardado en `ticket.correo_hilo`, las respuestas del solicitante siguen encontrando su ticket aunque el primer correo salga con retraso.

## Paquetes de la arquitectura

Los 50 comandos se reparten en tres paquetes: Usuario (CU1), Soporte (CU2 a CU6) y Reporte (CU7 y CU8). `HELP[]` es transversal y no pertenece a ningún paquete. El nombre del paquete encabeza la sección de cada caso de uso.

| Paquete | Caso de uso | Comandos |
| --- | --- | --- |
| Usuario | CU1. Gestión de usuarios | `LIST_USUARIO`, `VIEW_USUARIO`, `INSERT_USUARIO`, `UPDATE_USUARIO`, `DELETE_USUARIO`, `LIST_ROL` |
| Soporte | CU2. Integración del widget de chat en Moodle | `CREATE_INTERACCION`, `VIEW_INTERACCION` |
| Soporte | CU3. Lenguaje natural, categorías y base de conocimiento | `LIST_CATEGORIA`, `VIEW_CATEGORIA`, `INSERT_CATEGORIA`, `UPDATE_CATEGORIA`, `DELETE_CATEGORIA`, `LIST_PRIORIDAD`, `VIEW_PRIORIDAD`, `INSERT_PRIORIDAD`, `UPDATE_PRIORIDAD`, `DELETE_PRIORIDAD`, `LIST_FAQ`, `VIEW_FAQ`, `INSERT_FAQ`, `UPDATE_FAQ`, `DELETE_FAQ` |
| Soporte | CU4. Soporte humano, apertura de tickets y asignación | `LIST_TICKET`, `VIEW_TICKET`, `INSERT_TICKET`, `UPDATE_TICKET`, `DELETE_TICKET`, `LIST_ASIGNACION`, `VIEW_ASIGNACION`, `INSERT_ASIGNACION`, `UPDATE_ASIGNACION` |
| Soporte | CU5. Notificaciones por correo, respuestas e hilos | `INSERT_TICKET_MENSAJE`, `LIST_NOTIFICACION`, `VIEW_NOTIFICACION` |
| Soporte | CU6. Incidentes, bandejas y auditoría del bot | `LIST_BANDEJA`, `LIST_TICKET_HISTORIAL`, `LIST_AUDITORIA_BOT`, `VIEW_AUDITORIA_BOT` |
| Reporte | CU7. Indicadores y métricas de rendimiento (FRT, MTTR) | `VIEW_FRT_USUARIO`, `LIST_FRT_USUARIO`, `VIEW_FRT_GENERAL`, `VIEW_MTTR_USUARIO`, `LIST_MTTR_USUARIO`, `VIEW_MTTR_GENERAL` |
| Reporte | CU8. Reportes y estadísticas | `LIST_REPORTE_TICKET_USUARIO`, `LIST_REPORTE_TICKET_CATEGORIA`, `LIST_REPORTE_TICKET_PRIORIDAD`, `VIEW_REPORTE_BOT`, `LIST_REPORTE_CIERRE` |

## Usuario · CU1. Gestión de usuarios

CU1 tiene 6 comandos: el CRUD de `usuario` y la consulta de roles. Las categorías y prioridades que atiende un técnico o director se envían como listas opcionales (ids de categoría y códigos de prioridad) en `INSERT_USUARIO` y `UPDATE_USUARIO`, y se guardan en `usuario_categoria` y `usuario_prioridad`; el algoritmo de asignación las usa después.

### Usuarios

| Comando | Obligatorios | Opcionales | Rol | Qué hace |
| --- | --- | --- | --- | --- |
| `LIST_USUARIO` | — | `rol:string`, `activo:boolean`, `categoria_id:int`, `prioridad_codigo:string`, `buscar:string`, `pagina:int`, `limite:int` | D | Lista usuarios; `buscar` filtra por nombre, apellido, CI o correo, y `categoria_id` o `prioridad_codigo` muestran solo a quienes las atienden. |
| `VIEW_USUARIO` | `id:int` | — | D, T (propio) | Muestra el usuario, su rol, sus categorías y sus prioridades, cada una con su `asignado_en`. |
| `INSERT_USUARIO` | `ci:string`, `nombre:string`, `apellido:string`, `correo:string`, `rol:string` | `categoria_ids:List<int>`, `prioridad_codigos:List<string>` | D | Crea el usuario. Si el rol es interno, pone `sesion = TRUE` y guarda la contraseña como cadena vacía; si es externo, deja sesion = FALSE y contrasenia = NULL. Las listas crean sus filas en `usuario_categoria` y `usuario_prioridad`. |
| `UPDATE_USUARIO` | `id:int` | `ci:string`, `nombre:string`, `apellido:string`, `correo:string`, `rol:string`, `activo:boolean`, `reiniciar_contrasenia:boolean`, `categoria_ids:List<int>`, `prioridad_codigos:List<string>` | D | Actualiza los campos enviados; `activo=true` reactiva al usuario y una lista enviada reemplaza las categorías o prioridades actuales. |
| `DELETE_USUARIO` | `id:int` | — | D | Desactiva (`activo = FALSE`); nunca borra la fila (RN-04). |
| `LIST_ROL` | — | — | D | Lista los cinco roles fijos y su `es_interno`; es solo de consulta. |

Los cinco roles son fijos y la tabla `rol` solo los guarda: ningún comando crea, modifica ni desactiva roles, y LIST\_ROL solo los consulta. Los comandos de usuario reciben el rol por su nombre.

Validaciones:

- `rol` recibe el nombre de uno de los cinco roles fijos: `'DIRECTOR'`, `'TECNICO'`, `'DOCENTE'`, `'ESTUDIANTE'` o `'VISITANTE'`.
- `ci` y `correo` deben ser únicos (RN-03); un duplicado responde `E08` con el `id` del usuario que ya existe.
- `ci` es string porque un CI boliviano puede llevar extensión o complemento (por ejemplo, `"1234567-1B"`).
- Un director no puede desactivarse a sí mismo ni dejar el sistema sin ningún director activo.
- Desactivar un técnico con tickets abiertos responde `E08` y lista esos tickets, para reasignarlos antes.
- `sesion` no se envía como parámetro: indica que el usuario puede iniciar sesión en el sistema, así que se deriva de `rol.es_interno`. Si `UPDATE_USUARIO` cambia el rol a uno interno, pone sesion = TRUE y contrasenia = “”; a uno externo, sesion = FALSE y contrasenia = NULL. `reiniciar_contrasenia=true` vuelve la contraseña a cadena vacía.

Reglas de `categoria_ids` y `prioridad_codigos`:

- Solo se aceptan para usuarios con rol `'TECNICO'` o `'DIRECTOR'`; en otro rol responden `E08`.
- Cada id de categoría y cada código de prioridad debe existir y estar activo; si alguno no cumple, no se guarda nada y la respuesta lista los ids rechazados.
- En `UPDATE_USUARIO` la lista reemplaza el conjunto completo: los ids nuevos se insertan con `asignado_en` = ahora, los que ya estaban conservan su `asignado_en` y los que faltan se quitan. Una lista vacía `[]` quita todos; no enviar el parámetro no cambia nada.
- Un técnico sin categorías o sin prioridades no es candidato en la asignación automática.

Ejemplos:

- `INSERT_USUARIO[ci="8812345", nombre="Ana", apellido="Pérez", correo="ana@uagrm.edu.bo", rol="TECNICO", categoria_ids=[1,2,5], prioridad_codigos=["ALTA","MEDIA"]]`
- `UPDATE_USUARIO[id=7, categoria_ids=[1,2,3]]`
- `UPDATE_USUARIO[id=7, activo=true]`

## Soporte · CU2. Integración del widget de chat en Moodle

CU2 tiene 2 comandos y son exclusivos de los solicitantes (usuarios con `rol.es_interno = FALSE`): con ellos conversan con el bot por correo, igual que en el widget. `CREATE_INTERACCION` usa el verbo CREATE y no INSERT porque no inserta un registro fijo: agrega un mensaje y, según el estado, continúa o abre una conversación.

| Comando | Obligatorios | Opcionales | Rol | Qué hace |
| --- | --- | --- | --- | --- |
| `CREATE_INTERACCION` | `mensaje:string` | — | Solicitante | Envía un mensaje al bot y responde con lo que contesta el bot. El sistema decide si continúa la última conversación o abre una nueva. |
| `VIEW_INTERACCION` | — | — | Solicitante | Muestra solo la última conversación del remitente: su estado y todos sus mensajes por `orden`, indicando cuáles son del solicitante y cuáles del bot. |

Lógica de `CREATE_INTERACCION`:

1. Identifica al remitente por su correo; debe ser un usuario activo con `rol.es_interno = FALSE`. Si no, responde `E06`.
2. Busca su última `interaccion_bot` (la de mayor `fecha_creacion`). Si está en `'NO_RESUELTO'`, la continúa. Si no tiene ninguna, o la última está en `'ESCALADO'` o `'RESUELTO'`, crea una nueva con `estado = 'NO_RESUELTO'` y el remitente como `usuario_id`. El solicitante no indica a qué conversación va el mensaje.
3. Guarda el mensaje con `origen = 'USUARIO'` y `orden = MAX(orden) + 1`, dentro de una transacción (RN-06 a RN-08).
4. El bot procesa la conversación completa y guarda su respuesta con `origen = 'BOT'` y el `orden` siguiente.
5. Si el mensaje del solicitante indica que el bot lo ayudó (palabra clave de cierre, ver abajo), la conversación pasa a `'RESUELTO'`. Si el bot no puede resolverla, la escala: crea el ticket con el remitente como solicitante (sección 4 de la lógica de la BD) y la pasa a `'ESCALADO'`.
6. Responde al remitente con el texto del bot; si hubo escalado, incluye el código del ticket, y desde ahí la atención sigue en el hilo del ticket.

### Paso automático a RESUELTO

Una conversación en `'NO_RESUELTO'` pasa a `'RESUELTO'` por cualquiera de estas dos causas:

| Causa | Cuándo se cumple | Quién la aplica |
| --- | --- | --- |
| Palabra clave de cierre | El mensaje del solicitante, en minúsculas y sin tildes, contiene una frase de la lista (por ejemplo, “gracias”, “es eso”, “ya funciono”, “listo”) | `CREATE_INTERACCION`, al recibir el mensaje |
| Inactividad | Pasan 2 horas desde el último mensaje del bot sin respuesta del solicitante | Un proceso programado que revisa las conversaciones abiertas cada pocos minutos |

- Por ahora las 2 horas de inactividad quedan fijas en el código.
- Una palabra clave junto a una queja nueva no cierra la conversación: “gracias, pero sigue fallando” sigue en `'NO_RESUELTO'`. Una regla simple es no cerrar si el mensaje también contiene “pero”, “sigue” o “no funciona”; otra es que el clasificador del bot decida.
- Con palabra clave, el bot guarda y envía un mensaje de despedida. Por inactividad no se envía correo: el siguiente `CREATE_INTERACCION` simplemente abre una conversación nueva.

El siguiente `CREATE_INTERACCION` después de un `'RESUELTO'` o un `'ESCALADO'` abre una conversación nueva.

Ejemplos:

- `CREATE_INTERACCION[mensaje="No puedo subir mi tarea en Cálculo"]`
- `CREATE_INTERACCION[mensaje=@cuerpo]` (el mensaje va en el cuerpo del correo)
- `VIEW_INTERACCION[]`

## Soporte · CU3. Lenguaje natural, categorías y base de conocimiento

CU3 tiene 15 comandos: el CRUD completo de los tres catálogos que alimentan al bot (`categoria`, `prioridad` y `faq`). En los tres catálogos, DELETE desactiva (`activo = FALSE`) y la fila sigue visible en los tickets antiguos (RN-05).

### Categorías

| Comando | Obligatorios | Opcionales | Rol | Qué hace |
| --- | --- | --- | --- | --- |
| `LIST_CATEGORIA` | — | `activo:boolean`, `buscar:string`, `pagina:int`, `limite:int` | D, T | Lista las categorías. |
| `VIEW_CATEGORIA` | `id:int` | — | D, T | Muestra los datos de la categoría. |
| `INSERT_CATEGORIA` | `nombre:string`, `descripcion:string` | — | D | Crea la categoría; `descripcion` también es contexto del clasificador. |
| `UPDATE_CATEGORIA` | `id:int` | `nombre:string`, `descripcion:string`, `activo:boolean` | D | Actualiza los campos enviados. |
| `DELETE_CATEGORIA` | `id:int` | — | D | Desactiva la categoría. |

### Prioridades

| Comando | Obligatorios | Opcionales | Rol | Qué hace |
| --- | --- | --- | --- | --- |
| `LIST_PRIORIDAD` | — | `activo:boolean` | D, T | Lista las prioridades ordenadas por `peso_nivel`. |
| `VIEW_PRIORIDAD` | `codigo:string` | — | D, T | Muestra los datos de la prioridad. |
| `INSERT_PRIORIDAD` | `codigo:string`, `nombre:string`, `peso_nivel:int`, `sla_horas_resolucion:int` | — | D | Crea la prioridad; `codigo` es su PK y no se puede repetir. |
| `UPDATE_PRIORIDAD` | `codigo:string` | `nombre:string`, `peso_nivel:int`, `sla_horas_resolucion:int`, `activo:boolean` | D | Actualiza los campos enviados; el `codigo` no se cambia. |
| `DELETE_PRIORIDAD` | `codigo:string` | — | D | Desactiva la prioridad. |

`peso_nivel` debe ser mayor que 0 y único entre las prioridades activas; `sla_horas_resolucion` debe ser mayor que 0. Si el equipo necesita SLA en fracciones de hora (por ejemplo, 0.5), ese campo pasa a `double`.

El `codigo` lo define quien crea la prioridad (por ejemplo, `"ALTA"` o `"P1"`); se recomienda en mayúsculas y sin espacios. Es el valor que los demás comandos reciben en `prioridad_codigo` o `prioridad_codigos`.

### Preguntas frecuentes (FAQ)

| Comando | Obligatorios | Opcionales | Rol | Qué hace |
| --- | --- | --- | --- | --- |
| `LIST_FAQ` | — | `activo:boolean`, `buscar:string`, `pagina:int`, `limite:int` | D, T | Lista las FAQ; `buscar` filtra en pregunta y respuesta. |
| `VIEW_FAQ` | `id:int` | — | D, T | Muestra la FAQ completa y su autor. |
| `INSERT_FAQ` | `pregunta:string`, `respuesta:string` | `—` | D, T | Crea la FAQ con el remitente como autor; `respuesta=@cuerpo` toma el texto del cuerpo. |
| `UPDATE_FAQ` | `id:int` | `pregunta:string`, `respuesta:string`, `activo:boolean` | D, T (propio) | Actualiza la FAQ; un técnico solo edita las que redactó. |
| `DELETE_FAQ` | `id:int` | — | D | Desactiva la FAQ; el bot deja de consultarla. |

Las FAQ no se relacionan con las categorías. Cada FAQ guarda en `usuario_id` el PK del usuario interno que la creó, tomado automáticamente del remitente de `INSERT_FAQ`; no se envía como parámetro.

Ejemplos:

- `INSERT_CATEGORIA[nombre="Error 404", descripcion="La página del curso devuelve un error 404"]`
- `INSERT_PRIORIDAD[codigo="ALTA", nombre="Alta", peso_nivel=1, sla_horas_resolucion=8]`

## Soporte · CU4. Soporte humano, apertura de tickets y asignación

CU4 tiene 9 comandos sobre `ticket` y `asignacion`. El estado del ticket solo se cambia a mano en dos casos: el técnico lo marca `'RESUELTO'` con UPDATE y el director lo cierra con DELETE; los demás cambios los provocan eventos del sistema (asignación, respuestas).

### Tickets

| Comando | Obligatorios | Opcionales | Rol | Qué hace |
| --- | --- | --- | --- | --- |
| `LIST_TICKET` | — | `estado:string`, `prioridad_codigo:string`, `categoria_id:int`, `tecnico_id:int`, `solicitante_id:int`, `desde:fecha`, `hasta:fecha`, `pagina:int`, `limite:int` | D, T | Lista tickets ordenados por `peso_nivel` de la prioridad y luego por `fecha_creacion`. |
| `VIEW_TICKET` | `codigo:string` | — | D, T | Muestra los datos del ticket (categorías, técnico asignado, SLA restante) y una sola línea de tiempo con sus mensajes de respuesta, con un enlace de descarga por cada adjunto, y sus eventos de historial, ordenados por fecha\_creacion ascendente para no perder el orden de lo ocurrido. |
| `INSERT_TICKET` | `asunto:string`, `descripcion:string`, `prioridad_codigo:string`, `categoria_ids:List<int>` | `solicitante_ci:string` | D, T, Solicitante | Abre el ticket, lo asigna y lo deja en `'CLIENTE_ESPERANDO_RESPUESTA'` (ver Apertura de un ticket). `solicitante_ci` es obligatorio cuando quien lo abre es un usuario interno. |
| `UPDATE_TICKET` | `codigo:string` | `descripcion:string`, `estado:string` | D, T (propio) | Cambia la descripción o el estado y registra cada cambio en `ticket_historial` con un mensaje descriptivo. |
| `DELETE_TICKET` | `codigo:string`, `motivo:string` | — | D | Cierre manual: pasa a `'CERRADO'` (duplicado, spam o fuera de alcance) y registra `CIERRE_MANUAL`. |

Detalle por comando:

- `codigo` es la PK del ticket y tiene la forma `TCK-` más 7 dígitos incrementales con ceros a la izquierda: `TCK-0000001`, `TCK-0000002`, y así hasta `TCK-9999999`. Todos los comandos identifican el ticket por su `codigo`.
- `UPDATE_TICKET` solo cambia `descripcion` y `estado`. Por cada campo que cambia inserta una fila en `ticket_historial` con el remitente como `usuario_id` y un `mensaje` que describe la acción:
  - `descripcion`: evento `CAMBIO_DESCRIPCION` (valor nuevo de `tipo_evento`, que no cambia el estado), por ejemplo “Ana Pérez actualizó la descripción del ticket”.
  - `estado`: el evento del estado destino, por ejemplo `RESUELTO` con “Ana Pérez cambió el estado de CLIENTE\_ESPERANDO\_RESPUESTA a RESUELTO”. El único valor que se pone a mano es `'RESUELTO'`; los demás estados los provocan eventos del sistema (RN-20).
- Si ambos cambian en el mismo comando, se insertan las dos filas en la misma transacción. Un valor igual al actual no genera historial.
- `UPDATE_TICKET[codigo=…, estado="RESUELTO"]` solo se acepta desde `'CLIENTE_ESPERANDO_RESPUESTA'` o `'ESPERANDO_POR_CLIENTE'`; llena `fecha_resuelto`, registra `RESUELTO` y avisa al cliente por correo en el hilo.
- `DELETE_TICKET` sobre un ticket ya `'CERRADO'` responde `E08` (RN-21).

### Apertura de un ticket

`INSERT_TICKET` abre el ticket ya asignado: siempre termina con un técnico o un director a cargo y en `'CLIENTE_ESPERANDO_RESPUESTA'`, sin pasar por `'EN_ESPERA'`. Todo ocurre en una sola transacción.

1. **Solicitante.** Si el remitente es un solicitante (`rol.es_interno = FALSE`), él es el solicitante y `solicitante_ci` se ignora. Si es un usuario interno, `solicitante_ci` es obligatorio (`E03`): se busca el usuario activo con ese CI y se guarda su PK en `ticket.solicitante_id`; si no existe, `E07`.
2. **Validación.** `prioridad_codigo` debe existir y estar activa, y `categoria_ids` debe traer al menos una categoría, todas activas; si no, `E07` o `E08`.
3. **Código.** Se toma el siguiente número de una secuencia de la base de datos y se forma `TCK-` más 7 dígitos (en PostgreSQL, `'TCK-' || LPAD(nextval('seq_ticket')::text, 7, '0')`). La secuencia evita que dos correos simultáneos obtengan el mismo código.
4. **Coincidencia por categoría y prioridad.** Son candidatos los técnicos activos que tienen la prioridad del ticket en `usuario_prioridad` y sus categorías en `usuario_categoria`: primero los que cubren todas; si no hay, los que cubren al menos una, ordenados por cuántas cubren.
5. **Respaldo.** Si ningún técnico coincide, el ticket se asigna al primer director activo (el de menor PK).
6. **Análisis de FRT y MTTR.** Si hay varios técnicos candidatos, se calcula el puntaje de la sección 5.3 de la lógica de la BD (FRT, MTTR y carga actual) y gana el menor.
7. **Registro.** Se guarda el `ticket` con `interaccion_bot_id = NULL`, `tecnico_asignado_id`, `estado = 'CLIENTE_ESPERANDO_RESPUESTA'` y `fecha_creacion` = ahora (inicio del SLA); las filas de `ticket_categoria`; y una `asignacion` `'AUTOMATICA'` y `'APROBADA'` con su `usuario_asignacion` `'TECNICO_ASIGNADO'`.
8. **Hilo de correo.** El sistema genera el `Message-ID` del primer correo al solicitante, con el `codigo` en el asunto, y lo guarda en `ticket.correo_hilo`. Ese valor identifica después las respuestas del solicitante en el hilo.
9. **Historial y avisos.** Se registra `CREACION` con un mensaje como “Ticket TCK-0000105 abierto por Ana Pérez para Juan Rojas; estado CLIENTE\_ESPERANDO\_RESPUESTA”, y `ASIGNACION` con el elegido y su puntaje (o “director de respaldo”). Se notifica `TICKET_NUEVO` a los directores y `TICKET_ASIGNADO` al elegido.
10. **Respuesta.** El remitente recibe el `codigo` del ticket y el nombre de quien lo atiende.

En la lógica de la BD, el evento `CREACION` deja el ticket en `'EN_ESPERA'`; con esta regla deja `'CLIENTE_ESPERANDO_RESPUESTA'`, y hay que ajustar esa tabla de eventos.

### Asignaciones

| Comando | Obligatorios | Opcionales | Rol | Qué hace |
| --- | --- | --- | --- | --- |
| `LIST_ASIGNACION` | — | `ticket_codigo:string`, `estado:string`, `tipo_origen:string`, `pagina:int`, `limite:int` | D, T (propio) | Lista los trámites de asignación con sus participantes. |
| `VIEW_ASIGNACION` | `id:int` | — | D, T (propio) | Muestra el trámite, sus motivos y quién solicitó, recibió y aprobó. |
| `INSERT_ASIGNACION` | `ticket_codigo:string`, `tecnico_id:int` | `motivo:string` | D, T | Un director asigna directamente; un técnico solo solicita asignar el ticket a otro usuario (tabla de abajo). |
| `UPDATE_ASIGNACION` | `id:int`, `estado:string` | `motivo_resolucion:string` | D | Aprueba o rechaza una solicitud `'PENDIENTE'`. |

Comportamiento de `INSERT_ASIGNACION`:

| Quién lo envía | `tipo_origen` | Estado inicial | Efecto |
| --- | --- | --- | --- |
| Director | `'ASIGNACION_DIRECTA'` | `'APROBADA'` | Cambia `tecnico_asignado_id` de inmediato y registra `ASIGNACION` o `REASIGNACION`. `motivo` es opcional. |
| Técnico | `'SOLICITUD_TECNICO'` | `'PENDIENTE'` | Solicita asignar el ticket a otro usuario (`tecnico_id` distinto del suyo); `motivo` es obligatorio. El ticket no cambia hasta que un director la aprueba con `UPDATE_ASIGNACION`; si la rechaza, sigue con su técnico actual. |

Validaciones de asignación:

- El técnico destino debe estar activo y tener la prioridad y al menos una categoría del ticket; si no, `E08`.
- Un ticket solo admite una asignación `'PENDIENTE'` a la vez (RN-16).
- En `UPDATE_ASIGNACION`, `estado` solo admite `'APROBADA'` o `'RECHAZADA'`, y `motivo_resolucion` es obligatorio al rechazar (RN-15). Solo una aprobada cambia el ticket (RN-14).
- Toda solicitud notifica `SOLICITUD_ASIGNACION` a los directores, y su resolución notifica `SOLICITUD_RESUELTA` al técnico.

Ejemplos:

- `INSERT_TICKET[asunto="No puedo subir mi tarea", descripcion=@cuerpo, prioridad_codigo="ALTA", categoria_ids=[2], solicitante_ci="7654321"]`
- `UPDATE_TICKET[codigo="TCK-0000105", estado="RESUELTO"]`
- `INSERT_ASIGNACION[ticket_codigo="TCK-0000105", tecnico_id=9, motivo="Luis conoce el curso de Cálculo"]`
- `UPDATE_ASIGNACION[id=33, estado="RECHAZADA", motivo_resolucion="Ana ya lo está atendiendo"]`

## Soporte · CU5. Notificaciones por correo, respuestas e hilos

CU5 tiene 3 comandos: la respuesta de soporte al cliente y la bandeja de notificaciones internas. Los mensajes del hilo, sus adjuntos y el historial se consultan con VIEW\_TICKET (CU4). Las respuestas del cliente no son comandos: entran por la detección de hilo de la sección de flujo de recepción.

### Mensajes y adjuntos del ticket

| Comando | Obligatorios | Opcionales | Rol | Qué hace |
| --- | --- | --- | --- | --- |
| `INSERT_TICKET_MENSAJE` | `ticket_codigo:string`, `cuerpo:string` | — | D, T (propio) | Responde al cliente: guarda el mensaje de soporte, guarda los adjuntos opcionales del correo-comando y envía la respuesta en el hilo del ticket, con enlaces de descarga en lugar de adjuntos. |

`INSERT_TICKET_MENSAJE` hace los pasos de la sección 6.2 de la lógica de la BD:

1. Verifica que el remitente sea un usuario interno (`rol.es_interno = TRUE`); si no, `E06`.
2. Guarda el `ticket_mensaje` con `tipo_emisor = 'SOPORTE'`, canal\_origen = ‘WEB’ puesto automáticamente por el comando (así cumple el CHECK de RN-17), el remitente como `usuario_id`, `remitente_correo` y `remitente_nombre`.
3. Si el correo-comando trae archivos adjuntos (opcionales), guarda cada uno en `ticket_adjuntos` vinculado a ese mensaje, con `nombre_almacenado` UUID y su `nombre_original`.
4. Envía el correo al solicitante con `In-Reply-To` igual a `ticket.correo_hilo`, el `codigo` en el asunto. El correo es solo texto: por cada archivo incluye un enlace de descarga al endpoint de Spring Boot, no el archivo adjunto.
5. Si `fecha_respuesta` es NULL, la llena (inicio del FRT).
6. No cambia el estado del ticket: sigue en `'CLIENTE_ESPERANDO_RESPUESTA'`, y por eso tampoco registra `RESPUESTA_SOPORTE` en el historial (RN-23).

Como el ticket nunca pasa a `'ESPERANDO_POR_CLIENTE'` con este comando, el SLA no se pausa mientras se espera al cliente y ese tiempo cuenta en el MTTR.

Se rechaza con `E08` si el ticket está `'EN_ESPERA'` (sin técnico), `'CERRADO'`, o si el remitente no es el técnico asignado ni un director. Lo normal es `cuerpo=@cuerpo`, porque una respuesta casi nunca cabe en el asunto.

### Notificaciones internas

| Comando | Obligatorios | Opcionales | Rol | Qué hace |
| --- | --- | --- | --- | --- |
| `LIST_NOTIFICACION` | — | `leida:boolean`, `tipo:string`, `pagina:int`, `limite:int` | D, T (propio) | Lista las notificaciones del remitente, las no leídas primero, y marca como leídas las que muestra (leida = TRUE y fecha\_leida = ahora). |
| `VIEW_NOTIFICACION` | `id:int` | — | D, T (propio) | Muestra la notificación con sus `datos` (código del ticket, prioridad). También la marca como leída si no lo estaba. |

Cada comando de notificaciones trabaja sobre `notificacion_destinatario` del remitente: nadie ve ni marca las notificaciones de otro usuario. No hay INSERT ni DELETE porque las notificaciones las genera el sistema y son un registro.

Ejemplos:

- `INSERT_TICKET_MENSAJE[ticket_codigo="TCK-0000105", cuerpo=@cuerpo]` (con la respuesta y una captura adjunta en el cuerpo)

## Soporte · CU6. Incidentes, bandejas y auditoría del bot

CU6 tiene 4 comandos sobre las tablas actuales (bandejas e historial) y 2 para auditar las conversaciones del bot. Los incidentes se tratan como tickets: el modelo no tiene una entidad aparte para ellos.

### Bandejas e historial

| Comando | Obligatorios | Opcionales | Rol | Qué hace |
| --- | --- | --- | --- | --- |
| `LIST_BANDEJA` | `tipo:string` | `pagina:int`, `limite:int` | D, T | Lista los tickets de una bandeja predefinida, ordenados por `peso_nivel` y antigüedad. |
| `LIST_TICKET_HISTORIAL` | `ticket_codigo:string` | `tipo_evento:string` | D, T | Muestra la línea de tiempo del ticket: evento, quién lo provocó (o “Sistema”), `mensaje` y fecha. |

`ticket_historial` es un registro: no tiene INSERT, UPDATE ni DELETE por correo.

Valores de `tipo` en `LIST_BANDEJA`:

| tipo | Contenido | Rol |
| --- | --- | --- |
| `'MIS_TICKETS'` | Tickets abiertos asignados al remitente | D, T |
| `'POR_RESPONDER'` | Tickets del remitente en `'CLIENTE_ESPERANDO_RESPUESTA'` | D, T |
| `'ESPERANDO_CLIENTE'` | Tickets del remitente en `'ESPERANDO_POR_CLIENTE'` | D, T |
| `'SLA_EN_RIESGO'` | Tickets con evento `SLA_POR_VENCER` o `SLA_VENCIDO` y aún abiertos | D, T (propio) |
| `'SIN_ASIGNAR'` | Tickets en `'EN_ESPERA'` sin técnico | D |
| `'SOLICITUDES'` | Asignaciones en `'PENDIENTE'` | D |
| `'RESUELTOS'` | Tickets en `'RESUELTO'` que aún no se cierran | D, T (propio) |

### Auditoría del bot

La auditoría solo sirve para que un usuario interno revise las conversaciones del bot: no inserta ni modifica nada, y trabaja sobre `interaccion_bot` e `interaccion_mensaje`.

| Comando | Obligatorios | Opcionales | Rol | Qué hace |
| --- | --- | --- | --- | --- |
| `LIST_AUDITORIA_BOT` | — | `estado:string`, `usuario_id:int`, `desde:fecha`, `hasta:fecha`, `pagina:int`, `limite:int` | D, T | Lista las conversaciones del bot con su id, solicitante, estado, cantidad de mensajes, fecha y código del ticket si fue escalada. |
| `VIEW_AUDITORIA_BOT` | `id:int` | — | D, T | Muestra una conversación completa: sus datos y todos sus mensajes por `orden`, indicando cuáles son del solicitante y cuáles del bot. |

`estado` admite `'NO_RESUELTO'`, `'RESUELTO'` o `'ESCALADO'`. Si la revisión muestra una respuesta equivocada del bot, se corrige con `INSERT_FAQ` o `UPDATE_FAQ` (CU3).

Ejemplos:

- `LIST_BANDEJA[tipo="SIN_ASIGNAR"]`
- `LIST_TICKET_HISTORIAL[ticket_codigo="TCK-0000105"]`

## Reporte · CU7. Indicadores y métricas de rendimiento (FRT, MTTR)

CU7 tiene 6 comandos: 3 para FRT y 3 para MTTR, cada grupo con un alcance por usuario, una comparación entre usuarios y uno general. Todos calculan sobre `ticket` y `ticket_historial` con las fórmulas de la sección 7.4 de la lógica de la BD, cuentan un ticket en el periodo por su `fecha_creacion` y, si no se envían `desde` y `hasta`, toman los últimos 30 días.

Todos aceptan los mismos filtros opcionales: `desde:fecha`, `hasta:fecha`, `categoria_id:int` y `prioridad_codigo:string`. Los tiempos se informan en horas con un decimal, y un usuario sin tickets en el periodo muestra “sin datos” en lugar de 0, para no aparecer como el más rápido.

### FRT (tiempo de primera respuesta)

| Comando | Obligatorios | Opcionales | Rol | Qué hace |
| --- | --- | --- | --- | --- |
| `VIEW_FRT_USUARIO` | — | `usuario_id:int` + filtros | D, T (propio) | FRT de un técnico o director; sin `usuario_id`, usa al remitente. |
| `LIST_FRT_USUARIO` | — | `usuario_ids:List<int>`, `rol:string` + filtros | D | Ranking de FRT con una fila por usuario interno, del más rápido al más lento. |
| `VIEW_FRT_GENERAL` | — | filtros | D | FRT de todo el sistema. |

| Indicador | Cómo se calcula | Usuario | Usuarios | General |
| --- | --- | --- | --- | --- |
| FRT del técnico | Promedio de `fecha_respuesta` − fecha de su `ASIGNACION` | Sí | Sí | — |
| FRT del ticket | Promedio de `fecha_respuesta` − `fecha_creacion` | — | — | Sí |
| Tickets respondidos | Tickets con `fecha_respuesta` llena | Sí | Sí | Sí |
| Tickets sin primera respuesta | Tickets abiertos con `fecha_respuesta` NULL | Sí | Sí | Sí |

### MTTR (tiempo medio de resolución)

| Comando | Obligatorios | Opcionales | Rol | Qué hace |
| --- | --- | --- | --- | --- |
| `VIEW_MTTR_USUARIO` | — | `usuario_id:int` + filtros | D, T (propio) | MTTR de un técnico o director; sin `usuario_id`, usa al remitente. |
| `LIST_MTTR_USUARIO` | — | `usuario_ids:List<int>`, `rol:string` + filtros | D | Ranking de MTTR con una fila por usuario interno, del más rápido al más lento. |
| `VIEW_MTTR_GENERAL` | — | filtros | D | MTTR de todo el sistema. |

| Indicador | Cómo se calcula | Usuario | Usuarios | General |
| --- | --- | --- | --- | --- |
| MTTR | Promedio de (`fecha_resuelto` − asignación) − tiempo en pausa | Sí | Sí | Sí |
| Tickets resueltos | Tickets con evento `RESUELTO` | Sí | Sí | Sí |
| Tiempo en pausa promedio | Suma de intervalos en `'ESPERANDO_POR_CLIENTE'` por ticket | Sí | Sí | Sí |
| Cumplimiento de SLA | % de tickets con MTTR ≤ `sla_horas_resolucion` | Sí | Sí | Sí |
| Reaperturas | Tickets con evento `REAPERTURA` | Sí | Sí | Sí |

Ejemplos:

- `VIEW_FRT_USUARIO[desde=2026-11-01, hasta=2026-11-30]` (el técnico consulta su propio FRT del mes)
- `LIST_MTTR_USUARIO[rol="TECNICO", categoria_id=2]`
- `VIEW_MTTR_GENERAL[desde=2026-08-01, hasta=2026-12-15, prioridad_codigo="ALTA"]`

## Reporte · CU8. Reportes y estadísticas

Cinco comandos de solo consulta, para el director. Sus parámetros y reglas están en `docs/casos_de_uso/CU08 - Reportes y Estadísticas/CU08.md`.
