# Core

Infraestructura compartida. No conoce ningún módulo de negocio: los módulos dependen del core, nunca al revés. Java 17, JDBC con HikariCP y Flyway, sin Spring ni JPA.

## Estructura

```
Main, Sistema                  arranque y ensamblado de todas las piezas
core/
├── database/    ConexionBd, Db, Mapeador, Filtros, ConfiguracionBd, MigracionesDeEsquema, ErrorBaseDatos, ManejadorErrorBd, ConsolaBd
├── models/      una clase por tabla, con su mapeo y sus consultas
├── seeders/     RolSeeder, UsuarioSeeder, FaqSeeder, DatabaseSeeder
├── seguridad/   RolSistema, HashContrasenia
├── errores/     ErrorAplicacion, CodigoError, ErrorNoEncontrado, ManejadorDeErrores, ManejadorDeError, ResultadoManejo, manejadores genéricos
├── validacion/  Validador, Campo y campos tipados, Regla, ErrorValidacion, reglas/
├── comandos/    Comando, RegistradorDeComandos, ProcesadorDeComandos, ContextoDeCorreo, Paginacion, Pagina, FormatoRespuesta, GeneradorDeAyuda, ...
├── adjuntos/    ConfiguracionAdjuntos, AlmacenDeAdjuntos, AdjuntoRecibido, ArchivoAdjunto
├── notificaciones/ Notificaciones (guarda una notificación y sus destinatarios)
├── email/       contratos, lectura compartida, proveedores (propio, gmail), CorreoSaliente, ColaDeReintentos y respuestas a hilos
├── llm/         AsistenteLlm, MensajeChat, ConfiguracionGroq, ClienteGroq
└── logging/     Logger y sus destinos
utils/           PlantillaHtml
```

## database

- `ConexionBd` solo abre y cierra el pool HikariCP con `ConfiguracionBd`. Se crea una vez en `Sistema`; no verifica la base al crearse, así que una base caída da un error de conexión reintentable en la primera consulta.
- `Db` es la conexión reutilizable que usan los modelos: `consultar`, `consultarUno`, `ejecutar` (con un `Mapeador` de fila a objeto) y `transaccion(() -> ...)`. Se inicia con `Db.iniciar(conexion)`.
- `Filtros` arma el `WHERE` de las consultas de los LIST con los filtros que llegaron (`siHay`, `buscar` sin distinguir mayúsculas y con los comodines de `LIKE` escapados), siempre con parámetros y sin concatenar valores.
- `Db.transaccion(...)` se usa solo cuando varias escrituras dependen unas de otras: todo modelo consultado dentro participa de la transacción del hilo y se confirma o revierte junto. Fuera de ella cada sentencia se confirma sola.
- `ErrorBaseDatos` clasifica cualquier fallo de persistencia por su SQLSTATE en un `Tipo`: duplicado, referencia inválida, dato obligatorio, dato largo, dato inválido, conexión, concurrencia, tiempo agotado y desconocido. Cada tipo tiene un mensaje claro para el usuario; el log conserva la causa técnica pero sin los datos de la fila que PostgreSQL agrega al detalle (`Failing row contains (...)`), que pueden incluir contraseñas con hash; los tres últimos de la lista de recuperables se reintentan sin responder.
- `MigracionesDeEsquema` aplica con Flyway los scripts de `src/main/resources/db/migration`: un archivo por tabla, en orden de dependencias (`V1__crear_rol.sql`, `V2__crear_usuario.sql`, ... `V18__crear_usuario_asignacion.sql`). Después vinieron `V19__peso_nivel_unico_entre_activas.sql` (el peso de una prioridad es único solo entre las activas) y `V20__crear_secuencia_ticket.sql` (la secuencia `seq_ticket` de los códigos `TCK-`). Los cambios futuros son `V21__...`; nunca se edita un script ya aplicado. Una base que ya tenía el esquema se adopta como versión 18 sin tocar sus datos. `Main` migra al arrancar.
- `ConsolaBd`: `migrar`, `seed` y `reset --confirm`, ejecutados con `./mvnw exec:java -Dexec.mainClass=com.tecnoweb.correo.core.database.ConsolaBd -Dexec.args="seed"`.

## llm

- `AsistenteLlm.responder(instrucciones, mensajes)` devuelve la respuesta del modelo o `Optional.empty()` si no está disponible; quien lo use decide el mensaje de respaldo.
- `ClienteGroq` consulta la API de Groq (compatible con OpenAI) con el cliente HTTP del JDK. Lee `GROQ_API_KEY` y, opcionalmente, `GROQ_MODEL` (por defecto `openai/gpt-oss-20b`). Pide hasta 1000 tokens de respuesta y, con modelos `gpt-oss`, `reasoning_effort = low` para que el razonamiento no gaste los tokens. Ante un 429, un error 5xx o un tiempo agotado reintenta una vez (con `Retry-After`, con un tope de 4 s). Sin clave, con un error HTTP o con una respuesta inválida no lanza excepción: registra el fallo en el log y devuelve vacío. Nunca se registra la clave.
- `Sistema` lo ensambla como `asistente()` y lo usa el bot del CU2, que le da como contexto las FAQ más relevantes.

## errores

Todo error que el usuario puede leer extiende `ErrorAplicacion` (mensaje apto para el usuario). Cada área aporta su error y su manejador; `errores/` solo tiene el mecanismo:

| Error | Dónde vive |
|---|---|
| `ErrorAplicacion` (regla de negocio con un mensaje; E08) | `errores/` |
| `ErrorNoEncontrado` (E07) | `errores/` |
| `ErrorValidacion` (un mensaje por campo; E03 si solo faltan campos, E04 si no) | `validacion/` |
| `ErrorComando` (E01 de sintaxis, E02 comando inexistente, E05 parámetro no definido), `ErrorPermiso` (E06) | `comandos/` |
| `ErrorBaseDatos` | `database/` |

Cada `ErrorAplicacion` lleva su `CodigoError` (E01 a E08) y el manejador lo informa: aparece en el asunto de la respuesta (`Mesa de ayuda - Error E06`) y en su cuerpo. `ManejadorDeErrores` elige el primer manejador que corresponda (BD, aplicación, inesperado) y devuelve un `ResultadoManejo`: el mensaje para el usuario, si hay, el código y si debe reintentarse. Los servicios y controladores solo hacen `throw`; el manejo ocurre una vez, arriba.

## validacion

Motor propio, sin Jakarta. Cada campo se declara en cadena y termina en `.valor()`:

```java
Validador v = new Validador();
Validador v = new Validador(comando::valor);
String ci = v.campo("ci").texto().requerido().minCaracteres(5).maxCaracteres(20).valor();
Long id = v.campo("id").numero().requerido().minimo(1).valor();
v.verificar();
```

- `v.campo(nombre, valor)` elige el tipo con `texto()`, `correo()`, `numero()`, `booleano()` o `fecha()`; cada tipo ofrece solo sus reglas. Texto: `minCaracteres`, `maxCaracteres`, `soloLetras`, `soloNumeros`, `patron`. Número: `minimo`, `maximo`. Todos: `requerido`.
- `.valor()` convierte el dato al tipo, aplica las reglas y lo devuelve; si algo falla devuelve `null` y registra un solo error por campo (el primero). Un campo sin `requerido()` ausente vale `null` y no se valida más.
- `verificar()` lanza un `ErrorValidacion` con los errores de todos los campos.
- Por dentro cada regla es una clase de `validacion/reglas/` que implementa `Regla<T>`.

## comandos

Asunto del correo → ejecución del caso de uso:

```
Comando.desde -> RegistradorDeComandos.buscar -> rol permitido -> acción del controlador
```

- `Comando` es lo que llega en el asunto: `Comando.desde(asunto, cuerpo)` lee `COMANDO[clave=valor, ...]` y lo convierte en un comando con su nombre y sus parámetros tipados (texto, entero, decimal, booleano, fecha, lista; `@cuerpo` toma el texto del correo). `comando.valor("clave")` entrega un parámetro y `comando.verificarParametros(...)` rechaza los que el comando no define. `Comando.tieneFormato(asunto)` responde si el asunto es un comando sin lanzar excepción. La sintaxis completa está en `docs/comandos_globales.md`; por dentro se usa `AnalizadorLexico`, de uso interno del paquete.
- `ProcesadorDeComandos` busca el comando, comprueba el rol del remitente (consulta `Usuario.buscarPorCorreo`) y ejecuta. `HELP[]` la responde `GeneradorDeAyuda`, que lista cada comando con su acceso y su uso: los parámetros obligatorios sin marca y los opcionales con `?`.
- Un comando público no exige usuario ni siquiera registrado. Un comando restringido exige un usuario **activo** cuyo rol esté permitido: el rol se compara por su **código** (`DIR`, `TEC`, …) y su `es_interno` debe coincidir con el del rol declarado; si no, se responde `ErrorPermiso`.
- Un comando que necesita más que sus parámetros (el cuerpo del correo, los archivos adjuntos, el `Message-ID`) lo lee con `ContextoDeCorreo.actual()`, que el procesador deja disponible mientras ejecuta. Desde ahí también puede pedir cómo sale la respuesta: iniciar un hilo nuevo con su `Message-ID` y asunto (`iniciarHilo`) o adjuntar archivos (`adjuntarALaRespuesta`).
- `Paginacion`, `Pagina` y `FormatoRespuesta` son los ayudantes comunes de los LIST: leen `pagina` y `limite` (por defecto 20, máximo 100), arman el título "Página 1 de 4, 73 registros" y formatean fechas y valores.

## Flujo de un correo

```
Main (planificador, cada MAIL_INTERVALO_SEGUNDOS) -> ServicioDeCorreo.revisarBuzon()
  -> LectorDeCorreo (POP3/IMAP según MAIL_PROVIDER) -> ProcesadorDeCorreo
  -> FiltroDeAutomaticos (rebotes, respuestas automáticas, listas, el propio sistema: se descartan sin responder)
  -> ManejadorDeRespuestaDeHilo: ¿responde al hilo de un ticket? Sí: se guarda en el ticket y termina
  -> ProcesadorDeComandos (si no era de un hilo): Comando.desde -> RegistradorDeComandos (¿existe?) -> rol permitido
  -> Controlador (valida los campos) -> Servicio (negocio) -> Modelo (BD)
  <- Respuesta <- Servicio <- Controlador
  -> PlantillaHtml (según el tipo de Respuesta) -> EnviadorDeCorreo (SMTP) -> remitente
```

`Comando` es el comando que pidió el usuario (nombre y valores); `ComandoRegistrado`, en cambio, es la definición del comando (roles, uso y acción). La lectura del asunto no interviene en la respuesta.

El asunto del correo de respuesta es el título de la respuesta (`PlantillaHtml.asuntoDe`, por ejemplo «Mesa de ayuda - Solicitante Registrado», o `asuntoDeError` con su código, «Mesa de ayuda - Error E06»; la excepción es el correo que inicia el hilo de un ticket, cuyo asunto es `[TCK-0000105] <asunto del ticket>`), nunca una copia del comando recibido: el comando puede traer contraseñas y no debe quedar escrito en otro asunto.

Si algo lanza una excepción en cualquier punto, `ManejadorDeErrores` la convierte en el mensaje que se responde.

## email (patrón Estrategia)

`MAIL_PROVIDER` elige la **estrategia** (`ProveedorDeCorreo`); el flujo es **uno solo** para todas:

```
                    ┌─ ProveedorGmail:  abre IMAP SSL · marca leído · EnviadorGmail (JavaMail STARTTLS)
MAIL_PROVIDER ──────┤
                    └─ ProveedorPropio: abre POP3     · borra       · EnviadorSmtp (sockets)

ServicioDeCorreo ──► lector().leerPendientes ──► ProcesadorDeCorreo ──► enviador().enviar
   (contexto)              (estrategia)            (común)                (estrategia)
```

- `ServicioDeCorreo.revisarBuzon()` es lo que ejecuta el planificador de `Main`. Nunca lanza: si una tarea programada lanza, el planificador la cancela.
- `ProcesadorDeCorreo` decide qué hacer con cada correo, igual para ambos proveedores: descarta los automáticos (`FiltroDeAutomaticos`), ejecuta el comando y responde con el resultado o con el error (`ManejadorDeErrores` + `PlantillaHtml`). Un comando mal escrito **sí** recibe respuesta. Si el error pide reintentar (BD caída) relanza y el correo queda en el buzón; si falla el envío, el correo se da por procesado para no repetir el comando. Recuerda en memoria los últimos 1000 `Message-ID` para no repetir un correo dentro de la misma ejecución.
- `ArmadorDeMensaje` arma la respuesta igual para ambos (asunto UTF-8 RFC 2047, HTML, `Date`, `Message-ID`, `In-Reply-To` y `References` cuando contesta a un correo, y archivos adjuntos cuando los hay). Parte de un `CorreoSaliente`: destinatario, asunto, cuerpo, a qué mensaje responde, `Message-ID` propio opcional y archivos. `EnviadorGmail` la envía con `Transport`; `EnviadorSmtp` la escribe por su socket con *dot-stuffing*.
- `ColaDeReintentos` envuelve al enviador: si un envío falla por un error temporal, deja el `CorreoSaliente` completo (con su `Message-ID` y sus archivos) en una cola en memoria que se reintenta cada 15 segundos, hasta 5 veces. Un error permanente o el último intento fallido se descartan y quedan en el log; si el servicio se reinicia, la cola se pierde.
- Los correos de salida solo llevan archivos cuando un comando los pide (`VIEW_ADJUNTO`, `INSERT_TICKET_MENSAJE`). Los que llegan se guardan con `AlmacenDeAdjuntos` en la carpeta `PATH_FILE` con nombre UUID, con un tope por archivo `ADJUNTOS_MAX_MB` (por defecto 10); un archivo mayor se anota sin leerlo y el comando responde el error.
- `ManejadorDeRespuestaDeHilo` es la interfaz con la que un módulo reconoce los correos que responden a un hilo que el sistema inició; `ProcesadorDeCorreo` los consulta antes de leer el asunto como comando, así un módulo (el de tickets) participa sin que el core dependa de él.
- `LectorJavaMail` concentra la lectura común; cada `PoliticaDeBuzon` solo dice qué es pendiente y cómo se marca:

| | `propio` | `gmail` |
|---|---|---|
| Lectura | POP3 | IMAP con SSL |
| Qué lee | todos los correos del buzón | los no leídos **recibidos después de levantar el servicio**; los anteriores no se leen ni se tocan (`GMAIL_SOLO_NUEVOS=false` procesa todos los no leídos) |
| Al procesar | los borra del servidor (`PoliticaBorrarProcesados`) | los marca como leídos (`PoliticaMarcarLeidos`) |
| Envío | SMTP por sockets, sin cifrado | SMTP con STARTTLS |
| Autenticación | usuario y contraseña (POP3) | contraseña de aplicación (`GMAIL_APP_PASSWORD`) |

`ProveedoresDeCorreo` recibe las fábricas registradas y elige con `MAIL_PROVIDER`; no conoce los proveedores concretos. `Sistema` es el único sitio que los registra. Agregar un proveedor nuevo es implementar `ProveedorDeCorreo` y registrarlo ahí.

Gmail filtra por hora de arranque en dos pasos: `SEARCH UNSEEN SINCE <día>` en el servidor (IMAP solo compara por día) y luego, en el cliente, la hora exacta de recepción (`INTERNALDATE`) contra el instante en que se construyó `ProveedorGmail`. Al reiniciar, lo que llegó con el servicio apagado se ignora.

Sin cola en base de datos, si el proceso se cae entre ejecutar un comando y cerrar el buzón (POP3 borra recién en `QUIT`), ese correo puede procesarse otra vez al reiniciar.

## logging

`Logger` inyectable con destinos (`DestinoConsola`, `DestinoArchivo`) y filtro por nivel. Por defecto: consola, `access.log` (todo menos errores) y `error.log`. `logger.paraOrigen("X")` crea un logger con otro nombre y los mismos destinos.

## Pendiente

- Los avisos por correo de las notificaciones solo existen para las respuestas del solicitante a un ticket; el resto de notificaciones (ticket nuevo, asignaciones) se guardan sin enviarse.
- `CORREO_FALLIDO`: cuando un correo se descarta tras agotar los reintentos solo queda en el log; todavía no se avisa a los directores.
