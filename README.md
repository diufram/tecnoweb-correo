# TecnoWeb Correo

Sistema de gestión de servicios y reservas controlado por comandos via email.

## Requisitos

- **Java 21** o superior
- **PostgreSQL** (base de datos `db_grupo10sc`)
- **Servidor POP3/SMTP** configurado

## Configuración

### Variables de entorno (`.env`)

Copia `.env.example` a `.env` y configura tus credenciales:

```env
MAIL_HOST=mail.example.com
MAIL_EMAIL=system@example.com
MAIL_USER=system_user
MAIL_PASS=password_example
MAIL_PORT_POP3=110
MAIL_PORT_SMTP=25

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

- `HIBERNATE_LOG_LEVEL`: nivel de logs de Hibernate (`SEVERE`, `WARNING`, `INFO`, etc.).
- `HIBERNATE_SHOW_SQL`: `true/false` para imprimir SQL generado.
- `HIBERNATE_FORMAT_SQL`: `true/false` para formatear SQL en consola.
- `APP_LOG_FORMAT`: `maven` para ver logs tipo `[INFO] ...`, `jul` para formato Java por defecto.
- `APP_LOG_LEVEL`: nivel global de logs de la aplicacion (`INFO`, `WARNING`, `SEVERE`, etc.).
- `APP_LOG_COLORS`: `true/false` para colorear niveles en consola cuando usas formato `maven`.

## Comandos

### Compilar
```bash
./mvnw compile
```

### Ejecutar
```bash
./mvnw exec:java -Dexec.mainClass="com.tecnoweb.correo.Main"
```

### Construir JAR
```bash
./mvnw package
```

### Ejecutar desde JAR
```bash
java -jar target/tecnoweb-correo-1.0-SNAPSHOT.jar
```

## Comandos del Sistema (via email)

- `START[];` — menú principal
- `HELP[];` — ayuda de comandos
- `LIST[entidad];` — listar todos
- `LIST[entidad:atributos];` — listar por atributos
- `INSERT[entidad:campo=valor];` — insertar
- `UPDATE[entidad:id=x,campo=valor];` — actualizar
- `SHOW[entidad:id=x];` — mostrar uno
- `DELETE[entidad:id=x];` — eliminar
- `ESTADISTICAS[];` — reportes

## Entidades disponibles

- users, roles, clientes, servicios
- reservas, tickets, avances, depositos
- pagos, presupuestos, reserva_servicios
