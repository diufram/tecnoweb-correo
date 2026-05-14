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

### Ejecutar (recomendado)

```bash
./mvnw exec:java
```

### Ejecutar (alternativo explicito)

```bash
./mvnw exec:java -Dexec.mainClass="com.tecnoweb.correo.Main"
```

### Construir JAR

```bash
./mvnw package
```

### Ejecutar JAR

```bash
java -jar target/tecnoweb-correo-1.0-SNAPSHOT.jar
```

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

## Entidades

### Migradas al core nuevo

- `clientes`
- `productos`
- `lotes`
- `inventarios`

### Compatibilidad temporal (fallback legacy)

- Comandos/entidades aun no migrados se derivan por `LegacyCommandBridge`.

## Notas operativas

- POP3 funciona por polling periodico (no push).
- SMTP puede requerir auth, whitelist o relay permitido segun proveedor.
- El proyecto usa Hibernate con `hbm2ddl.auto=update`.
