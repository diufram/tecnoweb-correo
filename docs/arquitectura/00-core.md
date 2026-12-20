# Core

Infraestructura compartida. No conoce ningún módulo de negocio: los módulos dependen del core, nunca al revés. Java 17, JDBC con HikariCP y Flyway, sin Spring ni JPA.

## Estructura

```
Main, Sistema                  arranque y ensamblado de todas las piezas
core/
├── database/    ConexionBd, Db, Mapeador, ConfiguracionBd, MigracionesDeEsquema, ErrorBaseDatos, ManejadorErrorBd, ConsolaBd
├── models/      una clase por tabla, con su mapeo y sus consultas
├── seeders/     RolSeeder, UsuarioSeeder, FaqSeeder, DatabaseSeeder
├── seguridad/   RolSistema, HashContrasenia
├── errores/     ErrorAplicacion, ManejadorDeErrores, ManejadorDeError, ResultadoManejo, manejadores genéricos
├── validacion/  Validador, Campo y campos tipados, Regla, ErrorValidacion, reglas/
├── comandos/    Comando, RegistradorDeComandos, ProcesadorDeComandos, GeneradorDeAyuda, ...
├── email/       contratos, lectura compartida y proveedores (propio, gmail)
├── llm/         AsistenteLlm, MensajeChat, ConfiguracionGroq, ClienteGroq
└── logging/     Logger y sus destinos
utils/           PlantillaHtml
```

## database

- `ConexionBd` solo abre y cierra el pool HikariCP con `ConfiguracionBd`. Se crea una vez en `Sistema`; no verifica la base al crearse, así que una base caída da un error de conexión reintentable en la primera consulta.
- `Db` es la conexión reutilizable que usan los modelos: `consultar`, `consultarUno`, `ejecutar` (con un `Mapeador` de fila a objeto) y `transaccion(() -> ...)`. Se inicia con `Db.iniciar(conexion)`.
- `Db.transaccion(...)` se usa solo cuando varias escrituras dependen unas de otras: todo modelo consultado dentro participa de la transacción del hilo y se confirma o revierte junto. Fuera de ella cada sentencia se confirma sola.
- `ErrorBaseDatos` clasifica cualquier fallo de persistencia por su SQLSTATE en un `Tipo`: duplicado, referencia inválida, dato obligatorio, dato largo, dato inválido, conexión, concurrencia, tiempo agotado y desconocido. Cada tipo tiene un mensaje claro para el usuario; el log conserva la causa técnica pero sin los datos de la fila que PostgreSQL agrega al detalle (`Failing row contains (...)`), que pueden incluir contraseñas con hash; los tres últimos de la lista de recuperables se reintentan sin responder.
- `MigracionesDeEsquema` aplica con Flyway los scripts de `src/main/resources/db/migration`: un archivo por tabla, en orden de dependencias (`V1__crear_rol.sql`, `V2__crear_usuario.sql`, ... `V18__crear_usuario_asignacion.sql`). Los cambios futuros son `V19__...`; nunca se edita un script ya aplicado. Una base que ya tenía el esquema se adopta como versión 18 sin tocar sus datos. `Main` migra al arrancar.
- `ConsolaBd`: `migrar`, `seed` y `reset --confirm`, ejecutados con `./mvnw exec:java -Dexec.mainClass=com.tecnoweb.correo.core.database.ConsolaBd -Dexec.args="seed"`.

## llm

- `AsistenteLlm.responder(instrucciones, mensajes)` devuelve la respuesta del modelo o `Optional.empty()` si no está disponible; quien lo use decide el mensaje de respaldo.
- `ClienteGroq` consulta la API de Groq (compatible con OpenAI) con el cliente HTTP del JDK. Lee `GROQ_API_KEY` y, opcionalmente, `GROQ_MODEL` (por defecto `openai/gpt-oss-20b`). Sin clave, con un error HTTP o con una respuesta inválida no lanza excepción: registra el fallo en el log y devuelve vacío. Nunca se registra la clave.
- `Sistema` lo ensambla como `asistente()`.

## errores

Todo error que el usuario puede leer extiende `ErrorAplicacion` (mensaje apto para el usuario). Cada área aporta su error y su manejador; `errores/` solo tiene el mecanismo:

| Error | Dónde vive |
|---|---|
| `ErrorAplicacion` (regla de negocio con un mensaje) | `errores/` |
| `ErrorValidacion` (un mensaje por campo) | `validacion/` |
| `ErrorComando`, `ErrorPermiso` | `comandos/` |
| `ErrorBaseDatos` | `database/` |

`ManejadorDeErrores` elige el primer manejador que corresponda (BD, aplicación, inesperado) y devuelve un `ResultadoManejo`: el mensaje para el usuario, si hay, y si debe reintentarse. Los servicios y controladores solo hacen `throw`; el manejo ocurre una vez, arriba.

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
- `ProcesadorDeComandos` busca el comando, comprueba el rol del remitente (consulta `Usuario.buscarPorCorreo`) y ejecuta. `HELP[]` la responde `GeneradorDeAyuda`.
- Un comando público no exige usuario. Un comando restringido exige un usuario **activo** con un rol permitido; si está desactivado se responde `ErrorPermiso`.

## Flujo de un correo

```
Main (planificador, cada MAIL_INTERVALO_SEGUNDOS) -> ServicioDeCorreo.revisarBuzon()
  -> LectorDeCorreo (POP3/IMAP según MAIL_PROVIDER) -> ProcesadorDeCorreo
  -> FiltroDeAutomaticos (rebotes, respuestas automáticas, listas, el propio sistema: se descartan sin responder)
  -> ProcesadorDeComandos: Comando.desde -> RegistradorDeComandos (¿existe?) -> rol permitido
  -> Controlador (valida los campos) -> Servicio (negocio) -> Modelo (BD)
  <- Respuesta <- Servicio <- Controlador
  -> PlantillaHtml (según el tipo de Respuesta) -> EnviadorDeCorreo (SMTP) -> remitente
```

`Comando` es el comando que pidió el usuario (nombre y valores); `ComandoRegistrado`, en cambio, es la definición del comando (roles, uso y acción). La lectura del asunto no interviene en la respuesta.

El asunto del correo de respuesta es el título de la respuesta (`PlantillaHtml.asuntoDe`, por ejemplo «Mesa de ayuda - Solicitante Registrado», o `asuntoDeError`), nunca una copia del comando recibido: el comando puede traer contraseñas y no debe quedar escrito en otro asunto.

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
- `ArmadorDeMensaje` arma la respuesta igual para ambos (asunto UTF-8 RFC 2047, HTML, `Date`, `Message-ID`). `EnviadorGmail` la envía con `Transport`; `EnviadorSmtp` la escribe por su socket con *dot-stuffing*.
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

- Detección de respuestas a hilos de ticket (`In-Reply-To`/`References` ya se guardan en `CorreoRecibido.cabeceras`) y adjuntos, para el CU04.
