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
```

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
