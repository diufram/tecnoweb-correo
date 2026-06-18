# TecnoWeb Correo

Sistema de inventario controlado por comandos via email.
El sistema recibe correos (POP3), interpreta comandos en el asunto y responde resultados en HTML (SMTP).

## Estado actual

- Core nuevo activo en arquitectura modular (`shared/core`, `shared/infra`, `modules/*`).
- Flujo principal: `ClientPOP3` -> `EmailCommandApplicationService` -> `CommandDispatcher` -> `ClientSMTP`.
- Compatibilidad incremental: comandos no migrados aun pasan por fallback legacy (`LegacyCommandBridge`).

## Requisitos

- Java 21
- PostgreSQL
- Servidor de correo con POP3/SMTP configurado

## Configuracion

### Variables de entorno (`.env`)

Copia `.env.example` a `.env` y ajusta valores reales:

```env
MAIL_HOST=mail.example.com
MAIL_EMAIL=system@example.com
MAIL_USER=system_user
MAIL_PASS=password_example
MAIL_PORT_POP3=110
MAIL_PORT_SMTP=25
MAIL_SMTP_AUTH=false

DB_HOST=localhost
DB_PORT=5432
DB_USER=user_example
DB_PASS=password_example
DB_DATABASE=db_example

HIBERNATE_LOG_LEVEL=WARNING
HIBERNATE_SHOW_SQL=false
HIBERNATE_FORMAT_SQL=false

APP_LOG_FORMAT=maven
APP_LOG_LEVEL=INFO
APP_LOG_COLORS=true
```

### Variables de logging

- `HIBERNATE_LOG_LEVEL`: nivel de logs de Hibernate (`SEVERE`, `WARNING`, `INFO`, etc.).
- `HIBERNATE_SHOW_SQL`: `true/false` para mostrar SQL generado.
- `HIBERNATE_FORMAT_SQL`: `true/false` para formatear SQL.
- `APP_LOG_FORMAT`: `maven` (formato `[INFO] ...`) o `jul` (formato Java estandar).
- `APP_LOG_LEVEL`: nivel global de logs (`INFO`, `WARNING`, `SEVERE`, etc.).
- `APP_LOG_COLORS`: `true/false` para colorear niveles cuando `APP_LOG_FORMAT=maven`.

## Comandos de ejecucion

### Compilar

```bash
./mvnw compile
```

### Ejecutar en desarrollo (recomendado)

```bash
./mvnw exec:java
```

Este comando usa Maven para compilar y ejecutar el proyecto. No necesitas construir el JAR cada vez que haces cambios.

### Ejecutar (alternativo explicito)

```bash
./mvnw exec:java -Dexec.mainClass="com.tecnoweb.correo.Main"
```

### Resetear base de datos de pruebas

```bash
./mvnw exec:java -Dexec.mainClass="com.tecnoweb.correo.shared.infra.db.DatabaseCli" -Dexec.args="reset --confirm"
```

Este comando borra el esquema `public` completo y lo vuelve a crear. Es destructivo y solo debe usarse en pruebas.

Despues de resetear, al iniciar el proyecto Hibernate crea/actualiza las tablas porque el proyecto usa `hibernate.hbm2ddl.auto=update`.

### Correr seeders manualmente

```bash
./mvnw exec:java -Dexec.mainClass="com.tecnoweb.correo.shared.infra.db.DatabaseCli" -Dexec.args="seed"
```

Este comando ejecuta los seeders y termina el proceso. Los seeders insertan datos solo si la tabla correspondiente esta vacia.

Flujo recomendado para pruebas desde cero:

```bash
./mvnw exec:java -Dexec.mainClass="com.tecnoweb.correo.shared.infra.db.DatabaseCli" -Dexec.args="reset --confirm"
./mvnw exec:java -Dexec.mainClass="com.tecnoweb.correo.shared.infra.db.DatabaseCli" -Dexec.args="seed"
./mvnw exec:java
```

### Enviar correo de prueba

```bash
./mvnw exec:java -Dexec.args="--test-email tu-correo@ejemplo.com"
```

### Construir JAR

```bash
./mvnw package
```

Si cambias codigo Java y quieres ejecutar usando el JAR, debes volver a construirlo.

### Ejecutar JAR

```bash
java -jar target/tecnoweb-correo-1.0-SNAPSHOT.jar
```

Para usar los comandos de base de datos desde el JAR, indica la clase CLI en el classpath:

```bash
java -cp target/tecnoweb-correo-1.0-SNAPSHOT.jar com.tecnoweb.correo.shared.infra.db.DatabaseCli seed
java -cp target/tecnoweb-correo-1.0-SNAPSHOT.jar com.tecnoweb.correo.shared.infra.db.DatabaseCli reset --confirm
java -jar target/tecnoweb-correo-1.0-SNAPSHOT.jar --test-email tu-correo@ejemplo.com
```

## Seguridad

Antes de procesar cualquier comando por correo, el sistema valida que el remitente exista en la tabla `usuario`.

Si el correo no esta registrado, el sistema responde con un error de autorizacion y no ejecuta la accion solicitada.

Luego de esa validacion global, cada modulo puede aplicar reglas adicionales por rol. Por ejemplo:

- Ventas requieren que el remitente sea `cliente`.
- Compras, inventario y auditoria requieren los roles correspondientes (`propietario` o `proveedor`).

## Comandos por email

Formatos soportados (el `;` final es opcional):

- `START[];`
- `HELP[];`
- `LIST[entidad];`
- `LIST[entidad:atributo1,atributo2];`
- `SHOW[entidad:id=1];`
- `INSERT[entidad:campo=valor];`
- `UPDATE[entidad:id=1,campo=valor];`
- `DELETE[entidad:id=1];`

## Tablas

Nombres fisicos esperados en PostgreSQL:

- `auditoria`
- `cliente`
- `compra`
- `cuota`
- `detalle_compra`
- `inventario`
- `lote`
- `plan_pago`
- `producto`
- `propietario`
- `proveedor`
- `usuario`
- `venta`
- `venta_detalle`

## Notas operativas

- POP3 funciona por polling periodico (no push).
- SMTP puede requerir auth, whitelist o relay permitido segun proveedor.
- El proyecto usa Hibernate con `hbm2ddl.auto=update`.
