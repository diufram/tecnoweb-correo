# TecnoWeb Correo

Sistema de inventario controlado por comandos via email.
El sistema recibe correos (POP3), interpreta comandos en el asunto y responde resultados en HTML (SMTP).

## Estado actual

- Arquitectura modular activa (`shared/core`, `shared/infra`, `modules/*`).
- Flujo principal: `HiloPOPServer` -> `AnalizadorLexico` -> controladores de modulo -> `SMTPService`.
- POP3 revisa el inbox por polling cada 5 segundos.
- SMTP responde bajo demanda por cada comando procesado.
- POP3 y SMTP tienen timeouts para evitar bloqueos largos de red.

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

URL_PAGO_FASIL=https://api.example.com/
CALLBACK_PORT=3000
URL_CALLBACK=https://tu-ngrok.ngrok-free.app/callbacks/pagofacil
TC_TOKEN_SECRET=secret_example
TC_TOKEN_SERVICE=service_example
```

### Variables de logging

- `HIBERNATE_LOG_LEVEL`: nivel de logs de Hibernate (`SEVERE`, `WARNING`, `INFO`, etc.).
- `HIBERNATE_SHOW_SQL`: `true/false` para mostrar SQL generado.
- `HIBERNATE_FORMAT_SQL`: `true/false` para formatear SQL.
- `APP_LOG_FORMAT`: `maven` (formato `[INFO] ...`) o `jul` (formato Java estandar).
- `APP_LOG_LEVEL`: nivel global de logs (`INFO`, `WARNING`, `SEVERE`, etc.).
- `APP_LOG_COLORS`: `true/false` para colorear niveles cuando `APP_LOG_FORMAT=maven`.
- `URL_PAGO_FASIL`: URL base de PagoFacil.
- `CALLBACK_PORT`: puerto local del servidor HTTP de callbacks. Por defecto `3000`.
- `URL_CALLBACK`: URL de callback enviada a PagoFacil.
- `TC_TOKEN_SECRET` y `TC_TOKEN_SERVICE`: credenciales de autenticacion de PagoFacil.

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

Luego de esa validacion global, cada modulo aplica sus propias validaciones de datos.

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
- Los arrays se escriben como `[1,2,3]`.
- Las comas dentro de arrays no separan atributos.
- Los valores simples no deben contener punto y coma.
- Los nombres de entidad son singulares.

Entidades aceptadas por comando:

- `usuario`
- `producto`
- `proveedor`
- `compra`
- `compra_pendiente`
- `auditoria`
- `venta`
- `pago`
- `reporte`

Campos principales por entidad:

- `usuario`: `id`, `tipo`, `nombre`, `email`, `ci_nit`, `direccion`, `telefono`, `nit_facturacion`, `linea_credito`, `saldo_actual`, `empresa`.
- `producto`: `id`, `nombre_comercial`, `stock_actual`.
- `proveedor`: solo `LIST[proveedor];`. Para crear, modificar o desactivar proveedores se usa `usuario` con `tipo=proveedor`.
- `compra`: `id`, `proveedor_id`, `producto_id`, `cantidad`, `precio_unitario`, `observaciones`, `estado`.
- `compra_pendiente`: solo `LIST[compra_pendiente];`.
- `auditoria`: `accion`, `desde`, `hasta`, `email_usuario`.
- `venta`: `cliente_id`, `producto`, `cantidad`, `tipo_pago`, `cuotas`.
- `pago`: `venta_id`.
- `reporte`: `tipo`, `desde`, `hasta`, `umbral`, `dias`.

Estados validos para `compra`:

- `CONTRA_OFERTA`
- `APROBADO`
- `RECHAZADO`

Valores validos para `venta.tipo_pago`:

- `CONTADO`
- `CREDITO`

Si `tipo_pago=CREDITO`, el campo `cuotas` es obligatorio.

En venta, `cliente_id` identifica al cliente de la venta. `producto` y `cantidad` son arrays y deben tener el mismo tamano. Ejemplo: `producto=[1,2]` y `cantidad=[10,20]` vende 10 unidades del producto 1 y 20 unidades del producto 2.

PagoFacil:

- En venta al contado se genera un QR por el total completo.
- En venta a credito se crea el plan con N cuotas y se genera QR solo para la primera cuota.
- El codigo unico enviado como `paymentNumber` a PagoFacil se guarda en `cuota.id_transaccion_pago_facil`.
- En credito, solo la primera cuota queda con `id_transaccion_pago_facil`; las demas quedan pendientes para futuros pagos.
- Para pagar o regenerar el QR de la siguiente cuota pendiente, enviar `INSERT[pago:venta_id=ID];`. El sistema actualiza el `paymentNumber` vigente de esa cuota y devuelve el nuevo QR.

Callback PagoFacil:

- El sistema expone `POST /callbacks/pagofacil` en `CALLBACK_PORT`.
- En local, usar ngrok para exponer el puerto: `ngrok http 3000`.
- `URL_CALLBACK` debe apuntar a la URL publica de ngrok, por ejemplo `https://tu-ngrok.ngrok-free.app/callbacks/pagofacil`.
- PagoFacil envia `PedidoID`; el sistema lo busca en `cuota.id_transaccion_pago_facil`.
- Si `Estado=2`, la cuota se marca como `PAGADO`.
- Si todas las cuotas del plan estan pagadas, el plan y la venta pasan a `PAGADO`.

Ejemplo de prueba local del callback:

```bash
curl -X POST http://localhost:3000/callbacks/pagofacil \
  -H "Content-Type: application/json" \
  -d '{"PedidoID":"PAYMENT_NUMBER_AQUI","Fecha":"2026/06/18","Hora":"23:14:25","Estado":2,"MetodoPago":34}'
```

Ejemplos:

- `LIST[usuario];`
- `INSERT[usuario:tipo=cliente,nombre=Juan Perez,email=juan@test.com,ci_nit=123,direccion=Av Siempre Viva,telefono=77777777,nit_facturacion=123,linea_credito=1000,saldo_actual=0];`
- `INSERT[usuario:tipo=proveedor,nombre=Proveedor Uno,email=proveedor@test.com,ci_nit=987,direccion=Av Industrial,telefono=71111111,empresa=FarmaBol SRL];`
- `UPDATE[usuario:id=1,nombre=Juan Perez,email=juan@test.com,ci_nit=123,direccion=Av Siempre Viva,telefono=77777777,nit_facturacion=123,linea_credito=1500,saldo_actual=200];`
- `UPDATE[usuario:id=7,nombre=Proveedor Uno,email=proveedor@test.com,ci_nit=987,direccion=Av Industrial,telefono=71111111,empresa=FarmaBol SRL];`
- `DELETE[usuario:id=1];`
- `LIST[producto];`
- `INSERT[producto:nombre_comercial=Paracetamol,stock_actual=100];`
- `UPDATE[producto:id=1,nombre_comercial=Paracetamol 500mg,stock_actual=120];`
- `LIST[proveedor];`
- `INSERT[compra:proveedor_id=1,producto_id=1,cantidad=10,precio_unitario=25.5,observaciones=Compra urgente];`
- `UPDATE[compra:id=1,estado=CONTRA_OFERTA,cantidad=12,precio_unitario=24.5,observaciones=Contra oferta];`
- `UPDATE[compra:id=1,estado=APROBADO];`
- `UPDATE[compra:id=1,estado=RECHAZADO];`
- `LIST[compra_pendiente];`
- `LIST[auditoria];`
- `LIST[auditoria:accion=CREAR_USUARIO,desde=2026-01-01,hasta=2026-12-31,email_usuario=juan@test.com];`
- `INSERT[venta:cliente_id=1,producto=[1,2],cantidad=[2,1],tipo_pago=CONTADO];`
- `INSERT[venta:cliente_id=1,producto=[1,2],cantidad=[2,1],tipo_pago=CREDITO,cuotas=3];`
- `LIST[venta];`
- `INSERT[pago:venta_id=1];`
- `LIST[reporte];`
- `LIST[reporte:tipo=general];`
- `LIST[reporte:tipo=ventas,desde=2026-01-01,hasta=2026-12-31];`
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

- POP3 funciona por polling periodico cada 5 segundos (no push).
- SMTP puede requerir auth, whitelist o relay permitido segun proveedor.
- El proyecto usa Hibernate con `hbm2ddl.auto=update`.
- POP3 y SMTP usan timeouts de red de 10 segundos para evitar bloqueos indefinidos.
- Los logs muestran tiempos de conexion POP3, lectura de mensajes, procesamiento por mensaje, ciclo POP3 completo y envio SMTP.

## Seeders

Los seeders cargan datos iniciales solo si la tabla correspondiente esta vacia:

- `ClienteSeeder`: clientes de prueba.
- `PropietarioSeeder`: propietario/admin principal.
- `ProveedorSeeder`: proveedores de prueba.
- `ProductoSeeder`: productos, incluyendo productos con stock bajo para probar reportes.
- `LoteSeeder`: lotes, incluyendo lotes proximos a vencer.
- `InventarioSeeder`: inventario disponible por producto/lote.
- `CompraSeeder`: compras en estados `SOLICITUD`, `CONTRA_OFERTA`, `APROBADO` y `RECHAZADO`.
