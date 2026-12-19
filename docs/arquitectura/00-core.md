# Core

Infraestructura compartida. No conoce ningún módulo de negocio: los módulos dependen del core, nunca al revés. Java 17, JPA con Hibernate, sin Spring.

## Estructura

```
Main, Sistema                  arranque y ensamblado de todas las piezas
core/
├── database/    ConexionDatabase, ConfiguracionBd, Transacciones, ErrorBaseDatos, ManejadorErrorBd, ConsolaBd
├── models/      Rol, Usuario (solo entidades que son tabla)
├── repositorios/ UsuarioRepositorio, RolRepositorio
├── seeders/     RolSeeder, UsuarioSeeder, DatabaseSeeder
├── seguridad/   RolSistema, HashContrasenia
├── errores/     ErrorAplicacion, ManejadorDeErrores, ManejadorDeError, ResultadoManejo, manejadores genéricos
├── validacion/  Validador, Regla, ErrorValidacion, reglas/
├── comandos/    AnalizadorLexico, RegistradorDeComandos, ProcesadorDeComandos, GeneradorDeAyuda, ...
├── email/       contratos, lectura compartida y proveedores (propio, gmail)
└── logging/     Logger y sus destinos
utils/           PlantillaHtml
```

## database

- `ConexionDatabase` abre la conexión con reintentos y espera creciente (`DB_CONNECT_ATTEMPTS`, `DB_CONNECT_WAIT_MS`).
- `Transacciones.ejecutar(...)` abre una transacción por caso de uso y la asocia al hilo: todo repositorio usado dentro participa de ella. Con `() -> ...` la usan los servicios; con `gestor -> ...`, los repositorios.
- `ErrorBaseDatos` clasifica cualquier fallo de persistencia por su SQLSTATE en un `Tipo`: duplicado, referencia inválida, dato obligatorio, dato largo, dato inválido, conexión, concurrencia, tiempo agotado y desconocido. Cada tipo tiene un mensaje claro para el usuario; los tres últimos de la lista de recuperables se reintentan sin responder.
- `ConsolaBd`: `migrar`, `seed` y `reset --confirm`, ejecutados con `./mvnw exec:java -Dexec.mainClass=com.tecnoweb.correo.core.database.ConsolaBd -Dexec.args="seed"`.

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

Motor propio, sin Jakarta. `Validador` convierte cada valor al tipo esperado (`texto`, `correo`, `numero`, `booleano`, `fecha`), aplica las reglas del campo y acumula un solo error por campo; `verificar()` lanza `ErrorValidacion` con todos. Las reglas viven en `validacion/reglas/`, una por archivo (`Obligatorio`, `Longitud`, `SoloLetras`, `SoloNumeros`, `FormatoCorreo`, `Patron`, `Minimo`, `Maximo`) y se pueden usar solas, combinar en un campo o agrupar con `Todas`. Una regla nueva es una clase que implementa `Regla<T>`.

## comandos

Asunto del correo → ejecución del caso de uso:

```
AnalizadorLexico -> RegistradorDeComandos.buscar -> rol permitido -> acción del controlador
```

- `AnalizadorLexico` lee `COMANDO[v1, v2]` y entrega un `ComandoLeido` con valores tipados (texto, entero, booleano, vacío = `null`).
- `ProcesadorDeComandos` busca el comando, comprueba el rol del remitente (consulta `UsuarioRepositorio.buscarPorCorreo`) y ejecuta. `AYUDA[*]` la responde `GeneradorDeAyuda`.
- Un comando público no exige usuario. Que un usuario esté activo o no lo decide cada servicio, no el procesador.

## Flujo de un correo

```
LectorDeCorreo (POP3/IMAP) -> AnalizadorLexico -> RegistradorDeComandos (¿existe?) -> rol permitido
  -> Controlador (valida los campos) -> Servicio (negocio) -> Repositorio (BD)
  <- Respuesta <- Servicio <- Controlador
  -> PlantillaHtml (según el tipo de Respuesta) -> EnviadorDeCorreo (SMTP) -> remitente
```

`AnalizadorLexico` solo lee el asunto; no interviene en la respuesta. Si algo lanza una excepción en cualquier punto, `ManejadorDeErrores` la convierte en el mensaje que se responde.

## email

Contratos `LectorDeCorreo` y `EnviadorDeCorreo`, agrupados en `ProveedorDeCorreo`. `LectorJavaMail` concentra la lectura común (entrega el correo, lo borra del servidor solo si se guardó, lo conserva si falló). Cada proveedor aporta su configuración y su forma de conectarse:

| | `propio` | `gmail` |
|---|---|---|
| Lectura | POP3 | IMAP con SSL |
| Envío | SMTP por sockets, sin cifrado | SMTP con STARTTLS |
| Autenticación | usuario y contraseña | contraseña de aplicación (`GMAIL_APP_PASSWORD`) |

`ProveedoresDeCorreo` recibe las fábricas registradas y elige con `MAIL_PROVIDER`; no conoce los proveedores concretos. `Sistema` es el único sitio que los registra.

## logging

`Logger` inyectable con destinos (`DestinoConsola`, `DestinoArchivo`) y filtro por nivel. Por defecto: consola, `access.log` (todo menos errores) y `error.log`. `logger.paraOrigen("X")` crea un logger con otro nombre y los mismos destinos.

## Pendiente

- **Cola** de entrada y salida (en memoria con respaldo en `.txt`) y las tareas periódicas que leen el correo y envían las respuestas. Hoy `Main` arma todo y se conecta a la BD, pero no lee correo.
