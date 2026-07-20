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

- `HELP[];`
- `LIST[entidad];`
- `LIST[entidad:atributo1,atributo2];`
- `LIST[entidad:campo=valor,campo2=valor2];`
- `SHOW[entidad:id=1];`
- `INSERT[entidad:campo=valor];`
- `UPDATE[entidad:id=1,campo=valor];`
- `DELETE[entidad:id=1];`

Los nombres de entidad usados en comandos van en singular, igual que las tablas principales.

El orden de los campos no importa. Cada modulo busca los valores por nombre de campo.

Reglas del parser:

- El comando puede ir en el asunto o en el cuerpo del correo.
- El asunto tiene prioridad sobre el cuerpo.
- El `;` final es opcional.
- Los campos se escriben como `campo=valor`.
- Los campos se separan con coma.
- Los valores no deben contener comas ni punto y coma.
- Los nombres de entidad son singulares.

Entidades aceptadas por comando:

- `usuario`
- `producto`
- `proveedor`
- `compra`
- `compra_pendiente`
- `auditoria`
- `venta`

Campos principales por entidad:

- `usuario`: `id`, `name`, `email`, `ci_nit`, `direccion`, `telefono`, `linea_credito`, `saldo_actual`.
- `producto`: `id`, `nombre_comercial`, `stock_actual`.
- `proveedor`: solo `LIST[proveedor];`.
- `compra`: `id`, `proveedor_id`, `producto_id`, `cantidad`, `precio_unitario`, `observaciones`, `estado`.
- `compra_pendiente`: solo `LIST[compra_pendiente];`.
- `auditoria`: `accion`, `desde`, `hasta`, `email_usuario`.
- `venta`: `producto_id`, `cantidad`, `tipo_pago`, `cuotas`.

Estados validos para `compra`:

- `CONTRA_OFERTA`
- `APROBADO`
- `RECHAZADO`

Valores validos para `venta.tipo_pago`:

- `CONTADO`
- `CREDITO`

Si `tipo_pago=CREDITO`, el campo `cuotas` es obligatorio.

Ejemplos:

- `LIST[usuario];`
- `INSERT[usuario:name=Juan Perez,email=juan@test.com,ci_nit=123];`
- `UPDATE[usuario:id=1,telefono=77777777];`
- `DELETE[usuario:id=1];`
- `LIST[producto];`
- `INSERT[producto:nombre_comercial=Paracetamol,stock_actual=100];`
- `UPDATE[producto:id=1,nombre_comercial=Paracetamol 500mg,stock_actual=120];`
- `LIST[proveedor];`
- `LIST[compra];` (Actor Propietario: Ver el listado general de compras a proveedores con sus detalles)
- `LIST[compra:id=1];` (Actor Propietario: Ver el detalle de una compra especifica)
- `INSERT[compra:proveedor_id=1,producto_id=1,cantidad=10,precio_unitario=25.5,observaciones=Compra urgente];`
- `UPDATE[compra:id=1,estado=CONTRA_OFERTA,cantidad=12,precio_unitario=24.5,observaciones=Contra oferta];`
- `UPDATE[compra:id=1,estado=APROBADO];`
- `UPDATE[compra:id=1,estado=RECHAZADO];`
- `LIST[compra_pendiente];`
- `LIST[auditoria];`
- `LIST[auditoria:accion=CREAR_USUARIO,desde=2026-01-01,hasta=2026-12-31,email_usuario=juan@test.com];`
- `LIST[venta];` (Actor Cliente: Ver el listado general de sus compras realizadas con sus detalles)
- `LIST[venta:id=1];` (Actor Cliente: Ver el detalle de una de sus compras especificas)
- `INSERT[venta:producto_id=1,cantidad=2,tipo_pago=CONTADO];`
- `INSERT[venta:producto_id=1,cantidad=2,tipo_pago=CREDITO,cuotas=3];`
- `LIST[reporte];`
- `LIST[reporte:tipo=general];`
- `LIST[reporte:tipo=ventas];`
- `LIST[reporte:tipo=compras];`
- `LIST[reporte:tipo=inventario];`
- `LIST[reporte:tipo=usuarios];`
- `LIST[reporte:tipo=productos];`
- `LIST[reporte:tipo=mas_vendidos];`
- `LIST[reporte:tipo=stock_minimo];`
- `LIST[reporte:tipo=stock_minimo,umbral=5];`
- `LIST[reporte:tipo=por_vencer];`
- `LIST[reporte:tipo=por_vencer,dias=60];`
- `LIST[reporte:tipo=valor_inventario];`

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
