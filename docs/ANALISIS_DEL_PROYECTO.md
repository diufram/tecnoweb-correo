# Documentación Técnica y Análisis Integral del Proyecto: TecnoWeb Correo (SanaMed)

Este documento presenta un análisis exhaustivo de la estructura, arquitectura, flujo de funcionamiento, modelo de base de datos, módulos de negocio y librerías del proyecto **TecnoWeb Correo (Sistema de Inventario SanaMed)**.

---

## 1. Visión General del Proyecto

**TecnoWeb Correo (SanaMed Mail System v1.0)** es un sistema backend de gestión de inventario farmacéutico, compras a proveedores, ventas a clientes, planes de pago (al contado y a crédito), auditoría y reportes.

Su característica principal es que **opera mediante comandos enviados por correo electrónico**:
1. **Entrada por Correo (POP3):** Un demonio programado consulta periódicamente (cada 5 segundos) la bandeja de entrada de un servidor de correo mediante el protocolo **POP3**.
2. **Procesamiento Léxico y de Negocio:** Extrae el remitente, el asunto y el cuerpo del mensaje, valida que el remitente esté registrado en la base de datos y analiza el comando (ej. `LIST[producto];`, `INSERT[venta:...];`) mediante expresiones regulares.
3. **Salida por Correo (SMTP vía Sockets TCP):** Ejecuta la lógica de negocio sobre **PostgreSQL** usando **Hibernate/JPA** y envía la respuesta formateada en **HTML** (incluyendo tablas estilizadas o códigos QR embebidos en Base64 `cid:`) directamente a través de un cliente **SMTP sobre Sockets TCP puros**.
4. **Pasarela de Pagos y Webhook HTTP (Spring Boot + PagoFácil):** Para las ventas y pagos de cuotas, el sistema se conecta a la API REST de **PagoFácil** para generar códigos QR de cobro y levanta un servidor web con **Spring Boot** que expone un endpoint REST (`POST /callback`) para recibir la confirmación asíncrona del pago y notificar automáticamente al cliente por correo.

---

## 2. Estructura del Proyecto

El proyecto sigue una **arquitectura modular monolítica** organizada bajo el paquete base `com.tecnoweb.correo`, separando claramente los módulos de dominio (`modules/*`) del núcleo compartido e infraestructura (`shared/*`).

```text
tecnoweb-correo/
├── .env / .env.example                 # Variables de entorno (Credenciales Mail, BD, Logs, PagoFácil)
├── docker-compose.yaml                 # Contenedor Docker de PostgreSQL 15.0
├── pom.xml                             # Configuración de Maven, dependencias y plugins de empaquetado
├── README.md                           # Guía rápida de uso y referencia de comandos
├── docs/                               # Documentación del proyecto
└── src/
    └── main/
        ├── resources/
        │   └── META-INF/
        │       └── persistence.xml     # Configuración de la unidad de persistencia JPA (sanamedPU)
        └── java/com/tecnoweb/correo/
            ├── Main.java               # Punto de entrada principal (Spring Boot + Scheduler POP3)
            ├── modules/                # Módulos de dominio de negocio (Arquitectura en 3 capas)
            │   ├── auditoria/
            │   │   ├── AuditoriaController.java
            │   │   ├── AuditoriaService.java
            │   │   └── AuditoriaRepository.java
            │   ├── compras/
            │   │   ├── CompraController.java
            │   │   ├── CompraService.java
            │   │   └── CompraRepository.java
            │   ├── inventarios/
            │   │   ├── InventarioController.java
            │   │   ├── InventarioService.java
            │   │   └── InventarioRepository.java
            │   ├── pago/
            │   │   ├── PagoController.java
            │   │   ├── PagoService.java
            │   │   └── CuotaRepository.java
            │   ├── productos/
            │   │   ├── ProductoController.java
            │   │   ├── ProductoService.java
            │   │   └── ProductoRepository.java
            │   ├── proveedores/
            │   │   ├── ProveedorController.java
            │   │   ├── ProveedorService.java
            │   │   └── ProveedorRepository.java
            │   ├── reportes/
            │   │   ├── ReporteController.java
            │   │   ├── ReporteService.java
            │   │   └── ReporteRepository.java
            │   ├── usuarios/
            │   │   ├── UsuarioController.java
            │   │   ├── UsuarioService.java
            │   │   └── UsuarioRepository.java
            │   └── ventas/
            │       ├── CallbackController.java  # Endpoint REST Spring Boot para Webhook PagoFácil
            │       ├── PagoFacilService.java    # Cliente HTTP OkHttp para la API de PagoFácil
            │       ├── VentaController.java
            │       ├── VentaService.java
            │       └── VentaRepository.java
            └── shared/                 # Núcleo compartido y capa de infraestructura
                ├── core/
                │   ├── command/
                │   │   ├── AnalizadorLexico.java # Enrutador principal de comandos y validador de acceso
                │   │   └── Lexer.java            # Analizador sintáctico basado en Expresiones Regulares
                │   ├── dto/
                │   │   ├── CommandDTO.java       # Objeto de transferencia del comando parseado
                │   │   └── ResponseDTO.java      # Objeto de transferencia de respuesta (tabla/error/QR)
                │   └── email/
                │       └── EmailMessage.java     # Modelo simple de mensaje de correo (from, subject, body)
                └── infra/
                    ├── db/
                    │   ├── DatabaseCli.java      # Herramienta CLI para ejecutar "reset" y "seed"
                    │   ├── DatabaseResetter.java # Borrado y recreación del esquema "public" via JDBC
                    │   ├── HibernateUtil.java    # Gestor singleton de EntityManagerFactory (JPA + HikariCP)
                    │   ├── models/               # 14 Entidades JPA + BaseEntity
                    │   └── seeders/              # 7 Seeders de datos de prueba + Orquestador DataSeeder
                    ├── email/
                    │   ├── ConnectionMonitor.java# Monitor de conectividad por socket a puertos 110 y 25
                    │   ├── EmailTestService.java # Servicio CLI (--test-email) para probar QR + SMTP
                    │   ├── HiloPOPServer.java    # Lector de bandeja de entrada POP3 (javax.mail)
                    │   ├── MailCredentials.java  # Cargador de credenciales de correo desde .env
                    │   ├── SMTPService.java      # Generador de plantillas HTML y fachada de envío SMTP
                    │   └── SmtpSocketClient.java # Cliente SMTP a bajo nivel sobre java.net.Socket
                    └── logging/
                        ├── AppLogger.java        # Logger personalizado con colores ANSI, cajas y contadores
                        └── LoggingConfigurator.java # Configuración global de java.util.logging (JUL)
```

---

## 3. Cómo Funciona el Proyecto (Flujo de Ejecución)

### 3.1. Ciclo de Arranque (`Main.java`)
Cuando se inicia la aplicación mediante `com.tecnoweb.correo.Main`:
1. **Configuración de Logs:** Se inicializan `LoggingConfigurator.configure()` y `AppLogger.configure(true)` para silenciar los logs verbosos de Hibernate/HikariCP y mostrar logs limpios con colores ANSI en consola.
2. **Verificación de Base de Datos:** Se invoca `HibernateUtil.getEntityManager().close()`. Esto fuerza la inicialización del bloque estático de `HibernateUtil`, el cual lee las variables `.env`, configura el pool de conexiones **HikariCP**, se conecta a **PostgreSQL** y, gracias a `hibernate.hbm2ddl.auto=update`, crea o actualiza automáticamente las 14 tablas del esquema.
3. **Modo de Prueba por CLI (`--test-email`):** Si se pasa el argumento `--test-email correo@ejemplo.com`, ejecuta `EmailTestService`, genera un QR de prueba de `0.01 BOB` en PagoFácil, lo envía por correo y finaliza la ejecución.
4. **Servidor Web Spring Boot:** Si no está en modo prueba, ejecuta `SpringApplication.run(Main.class, args)`, levantando el servidor embebido Tomcat (por defecto en el puerto `8080`) para escuchar los webhooks de PagoFácil en `CallbackController`.
5. **Polling POP3 Programado:** Crea una instancia de `HiloPOPServer` y la programa en un `ScheduledExecutorService` (`Executors.newScheduledThreadPool(1)`) para ejecutarse **cada 5 segundos** (`scheduleAtFixedRate`).

---

### 3.2. Flujo Completo de Procesamiento de un Comando por Correo

```mermaid
sequenceDiagram
    actor Usuario as Usuario (Cliente / Proveedor / Propietario)
    participant POP3 as Servidor Correo (POP3 :110)
    participant HiloPOP as HiloPOPServer
    participant Analizador as AnalizadorLexico & Lexer
    participant Modulo as Controller -> Service -> Repository
    participant DB as PostgreSQL (Hibernate)
    participant SMTP as SMTPService & SmtpSocketClient (:25)

    Usuario->>POP3: Envía correo con comando en Asunto o Cuerpo
    loop Cada 5 segundos
        HiloPOP->>POP3: Conecta a INBOX (READ_WRITE) y obtiene mensajes no leídos
        HiloPOP->>Analizador: textoCuerpo(from + "\n" + subject + "\n" + body)
        Analizador->>DB: ¿Existe el email del remitente en tabla "usuario"?
        alt Usuario NO registrado
            Analizador->>SMTP: mensajeNoAutorizado(from)
            SMTP->>Usuario: Envía HTML "Acceso denegado"
        else Usuario Registrado
            Analizador->>Analizador: Lexer.analizarMensaje(comando)
            alt Comando HELP[];
                Analizador->>SMTP: mensajeHelp(from)
                SMTP->>Usuario: Envía HTML con manual completo de comandos
            else Comando inválido o no reconocido
                Analizador->>SMTP: mensajeComandoInvalido(from, texto)
                SMTP->>Usuario: Envía HTML "Comando no reconocido"
            else Comando válido (LIST, INSERT, UPDATE, DELETE)
                Analizador->>Modulo: Invoca controlador correspondiente (CommandDTO)
                Modulo->>DB: Ejecuta consultas/transacciones JPA y registra Auditoría
                DB-->>Modulo: Entidades / Resultados
                Modulo-->>Analizador: Retorna ResponseDTO (datos, error o imagen QR Base64)
                Analizador->>SMTP: mensaje(from, responseDTO)
                SMTP->>Usuario: Envía HTML con Tabla de Resultados, Error o QR Inline
            end
        end
        HiloPOP->>POP3: Marca mensaje como DELETED y cierra carpeta (expunge)
    end
```

#### Detalles clave del procesamiento de correo:
- **Prioridad del Asunto sobre el Cuerpo:** `HiloPOPServer.buildEmailTexto()` concatena en líneas separadas:
  1. Línea 1: Dirección de correo del remitente (`from`).
  2. Línea 2: El asunto del correo (`subject`), si no está vacío.
  3. Línea 3+: El cuerpo en texto plano (`body`), si no está vacío.
  Cuando `AnalizadorLexico` extrae el comando, si el comando está en el asunto (sin saltos de línea extra) o en el cuerpo (cuando el asunto está vacío), `Lexer` lo evalúa sobre la cadena resultante.
- **Borrado automático del buzón:** Todo mensaje procesado (sea aceptado o rechazado por autorización) se marca con `Flags.Flag.DELETED` y al cerrar el `Folder` con `folder.close(true)` se elimina del servidor POP3 para no reprocesarlo en el siguiente ciclo de 5 segundos.
- **Cliente SMTP propio por Sockets (`SmtpSocketClient.java`):** En lugar de usar `Transport.send` de JavaMail para enviar correos, el proyecto implementa el protocolo SMTP directamente sobre `java.net.Socket`:
  - Abre conexión TCP al host y puerto SMTP (`MAIL_HOST`:`MAIL_PORT_SMTP`, timeout de 10s).
  - Envía los comandos SMTP: `HELO`, `MAIL FROM:<...>`, `RCPT TO:<...>`, `DATA` y `QUIT`.
  - Codifica todo el cuerpo HTML en **Base64 MIME** (`Content-Transfer-Encoding: base64`, líneas de 76 caracteres) con `UTF-8` para evitar problemas de caracteres especiales o saltos de línea.
  - Cuando el `ResponseDTO` incluye una imagen QR (`hasInlineImage() == true`), construye un correo `multipart/related` con un `boundary` dinámico: la primera parte es el `text/html` que referencia `<img src='cid:qrPagoFacil'/>` y la segunda parte es `image/png` en Base64 con el encabezado `Content-ID: <qrPagoFacil>`.

---

### 3.3. Analizador Léxico y Sintaxis de Comandos (`Lexer.java` y `AnalizadorLexico.java`)

El `Lexer` normaliza el texto recibido asegurándose de que termine en punto y coma (`;`) —por lo que el `;` final es opcional para el usuario— y lo valida contra **8 expresiones regulares**:

| Operación | Expresión Regular en `Lexer.java` | Propósito |
| :--- | :--- | :--- |
| `HELP` | `^HELP\[\];$` | Devuelve el manual interactivo HTML de todos los comandos. |
| `ATENTIONS` | `^ATENTIONS\[\];$` | Reconocido en `Lexer`, sin acción asignada en `AnalizadorLexico`. |
| `LIST` (simple) | `^LIST\[[a-zA-Z0-9_]+\];$` | Lista todos los registros de una entidad (ej. `LIST[producto];`). |
| `LIST` (con filtros) | `^LIST\[[a-zA-Z0-9_]+:(?:[a-zA-Z0-9_]+(?:=[^;]+)?,)*[a-zA-Z0-9_]+(?:=[^;]+)?\];$` | Lista filtrando por atributos `clave=valor` (ej. `LIST[reporte:tipo=ventas];`). |
| `INSERT` | `^INSERT\[[a-zA-Z0-9_]+:(?:[a-zA-Z0-9_]+=[^;]+,)*[a-zA-Z0-9_]+=[^;]+\];$` | Crea un registro o transacción pasando pares `clave=valor` separados por coma. |
| `UPDATE` | `^UPDATE\[[a-zA-Z0-9_]+:(?:[a-zA-Z0-9_]+=[^;]+,)*[a-zA-Z0-9_]+=[^;]+\];$` | Modifica un registro existente (requiere `id=...` y los campos a cambiar). |
| `SHOW` | `^SHOW\[[a-zA-Z0-9_]+:[a-zA-Z0-9_]+=\w+\];$` | Reconocido en `Lexer` para mostrar detalle individual. |
| `DELETE` | `^DELETE\[[a-zA-Z0-9_]+:[a-zA-Z0-9_]+=\w+\];$` | Desactiva lógicamente (Soft Delete) un registro por `id` (ej. `DELETE[usuario:id=1];`). |

El resultado del `Lexer` se encapsula en un `CommandDTO`, el cual transforma la cadena de parámetros `campo1=valor1,campo2=valor2` en una matriz bidimensional `String[][]` (`getAttributesValue()`) donde cada fila es un par `[clave, valor]`. Gracias a esto, **el orden en que el usuario escriba los parámetros no importa**.

---

## 4. Análisis Detallado de los Módulos de Negocio

Cada módulo dentro de `src/main/java/com/tecnoweb/correo/modules/` implementa el patrón **Controller -> Service -> Repository**:

### 4.1. Módulo de Usuarios y Proveedores (`modules/usuarios` y `modules/proveedores`)
- **Jerarquía de Usuarios:** Existen tres tipos de usuarios en el sistema: `Cliente`, `Proveedor` y `Propietario`.
- **Listado (`LIST[usuario];` y `LIST[proveedor];`):**
  - `LIST[usuario];` devuelve únicamente usuarios de tipo `Cliente` y `Proveedor` (`WHERE TYPE(u) IN (Cliente, Proveedor)`), ocultando a los propietarios por seguridad.
  - `LIST[proveedor];` devuelve exclusivamente los proveedores registrados (`ID`, `NOMBRE`, `EMPRESA`, `EMAIL`, `TELEFONO`).
- **Creación (`INSERT[usuario:...];`):**
  - Requiere `tipo=cliente` o `tipo=proveedor`, además de `nombre`, `email`, `ci_nit`, `direccion`, `telefono`.
  - Si es `cliente`: exige `nit_facturacion` y acepta opcionalmente `linea_credito` (defecto `0.0`) y `saldo_actual` (defecto `0.0`).
  - Si es `proveedor`: exige el campo `empresa`.
- **Modificación (`UPDATE[usuario:id=...];`) y Desactivación (`DELETE[usuario:id=...];`):**
  - Permite actualizar datos o aplicar borrado lógico (`deletedAt = LocalDateTime.now()`) a clientes y proveedores.
  - **Protección de Propietario:** Si el `id` pertenece a un `Propietario`, el servicio bloquea la modificación o eliminación retornando `"Usuario no encontrado"`.

### 4.2. Módulo de Productos (`modules/productos`)
- Permite listar (`LIST[producto];`), crear (`INSERT[producto:nombre_comercial=...,stock_actual=...];`) y modificar (`UPDATE[producto:id=...,nombre_comercial=...,stock_actual=...];`) productos farmacéuticos.
- Valida que `nombre_comercial` no se duplique (comparación case-insensitive `LOWER(p.nombreComercial)`).

### 4.3. Módulo de Compras a Proveedores (`modules/compras`)
Gestiona el ciclo de negociación y abastecimiento entre el `Propietario` y los `Proveedores`:
1. **Solicitud Inicial (`INSERT[compra:proveedor_id=...,producto_id=...,cantidad=...,precio_unitario=...,observaciones=...];`):**
   - Crea una `Compra` en estado **`SOLICITUD`** con su respectivo `DetalleCompra` y calcula automáticamente el `subtotal` y `montoTotal`.
2. **Contra Oferta (`UPDATE[compra:id=...,estado=CONTRA_OFERTA,cantidad=...,precio_unitario=...,observaciones=...];`):**
   - Permite al proveedor proponer una nueva cantidad y/o precio unitario cuando la compra está en estado `SOLICITUD`. Recalcula el subtotal y monto total y pasa la compra a estado **`CONTRA_OFERTA`**.
3. **Aprobación o Rechazo (`UPDATE[compra:id=...,estado=APROBADO];` o `RECHAZADO`):**
   - Permite cambiar el estado de una compra que esté en `SOLICITUD` o `CONTRA_OFERTA` a **`APROBADO`** o **`RECHAZADO`**.
4. **Consultas (`LIST[compra];` y `LIST[compra:id=1];`):**
   - Muestra el listado general o el detalle de una compra específica junto con los datos del proveedor y productos.

### 4.4. Módulo de Inventarios (`modules/inventarios`)
- **Compras Pendientes (`LIST[compra_pendiente];`):** Lista todas las órdenes de compra que aún se encuentran en estado `SOLICITUD` o `CONTRA_OFERTA`.
- **Gestión de Stock por Lotes con Algoritmo FEFO (First Expired, First Out):**
  - El stock físico se almacena en la entidad `Inventario`, que vincula un `Producto` con un `Lote` (el cual posee `fechaIngreso` y `fechaVencimiento`) y un `costoUnitarioLote`.
  - Cuando se realiza una venta (`reservarStock`), `InventarioRepository` consulta todos los registros de inventario con `cantidadDisponible > 0` para ese producto **ordenados por fecha de vencimiento ascendente (`ORDER BY l.fechaVencimiento ASC`)**.
  - Va descontando las unidades comenzando por el lote más próximo a vencer (y si un lote no alcanza, toma la diferencia del siguiente lote), actualizando también el `stockActual` global en la tabla `producto` dentro de la misma transacción.

### 4.5. Módulo de Ventas, Pasarela PagoFácil y Pagos de Cuotas (`modules/ventas` y `modules/pago`)

```mermaid
sequenceDiagram
    actor Cliente
    participant Correo as AnalizadorLexico / VentaService / PagoService
    participant PF as API PagoFácil (OkHttp)
    participant DB as PostgreSQL
    participant Webhook as CallbackController (Spring Boot :8080)
    participant SMTP as SMTPService

    Cliente->>Correo: INSERT[venta:producto_id=1,cantidad=2,tipo_pago=CREDITO,cuotas=3];
    Correo->>DB: Verifica stock disponible (FEFO) y obtiene costoUnitarioLote
    Correo->>PF: 1. POST /login (tcTokenSecret, tcTokenService)<br/>2. POST /generate-qr (monto, cliente, callbackUrl)
    PF-->>Correo: Retorna transactionId y qrBase64
    Correo->>DB: Reserva stock en Inventario/Producto y guarda Venta + PlanPago + Cuotas
    Correo->>SMTP: Envía correo HTML con QR embebido (cid:qrPagoFacil)
    SMTP-->>Cliente: Recibe correo con el QR de pago

    Note over Cliente,Webhook: El cliente escanea el QR desde su app bancaria y paga

    PF->>Webhook: POST /callback (JSON con PedidoID / transactionId)
    Webhook->>DB: Busca Cuota por idTransaccionPagoFacil y la marca COMPLETADO
    Webhook->>DB: ¿Quedan cuotas pendientes en el PlanPago? (Si no, marca PlanPago COMPLETADO)
    Webhook->>SMTP: mensajePagoCuotaConfirmado(...)
    SMTP-->>Cliente: Recibe correo HTML "Confirmación de Pago"
    Webhook-->>PF: HTTP 200 OK {"status": "success", ...}
```

1. **Creación de Venta (`INSERT[venta:producto_id=...,cantidad=...,tipo_pago=...,cuotas=...];`):**
   - Soporta dos modalidades de pago:
     - **`CONTADO`:** Crea un `PlanPago` en estado `PENDIENTE` con **1 sola cuota** por el 100% del total y vencimiento al día siguiente (`plusDays(1)`), vinculada al `idTransaccion` devuelto por PagoFácil.
     - **`CREDITO`:** Exige el parámetro `cuotas` (> 0). Crea un `PlanPago` en estado `PENDIENTE` y divide el monto total en $N$ cuotas mensuales (`plusMonths(i)`), ajustando el redondeo de centavos en la última cuota.
   - Llama a `PagoFacilService.generarQr(...)`, que primero se autentica en `POST {URL_PAGO_FASIL}/login` enviando los headers `tcTokenSecret` y `tcTokenService`, obtiene un `Bearer accessToken`, y luego invoca `POST {URL_PAGO_FASIL}/generate-qr` enviando el detalle del pedido y el `callbackUrl`.
   - Devuelve al usuario por correo una tarjeta resumen junto con la imagen PNG del código QR incrustada.
2. **Solicitud de QR para Pago de Cuota Individual (`INSERT[pago:cuota_id=1];`):**
   - Permite generar un nuevo código QR en PagoFácil para pagar una cuota específica que esté en estado `PENDIENTE`.
   - Actualiza el campo `idTransaccionPagoFacil` de la cuota con el nuevo ID de transacción y envía el QR por correo al cliente.
3. **Confirmación Automática vía Webhook (`CallbackController.java`):**
   - Expone el endpoint HTTP `POST /callback` a través de Spring Boot.
   - Cuando PagoFácil notifica un pago exitoso, `PagoService.procesarCallback(payload)` extrae el identificador de transacción (`PedidoID`, `pedidoId`, `paymentNumber`, `transactionId` o `idTransaccion`).
   - Busca la `Cuota` correspondiente en la base de datos:
     - Si ya estaba `COMPLETADO`, responde `status: already_processed` (idempotencia).
     - Si estaba `PENDIENTE`, ejecuta `CuotaRepository.completarCuotaYEvaluarPlan(cuotaId)` en una transacción atómica: marca la cuota como `COMPLETADO` y verifica si todas las cuotas del `PlanPago` ya están completadas; de ser así, cambia el estado del `PlanPago` a `COMPLETADO`.
   - Finalmente, envía un correo automático de confirmación al cliente detallando el número de cuota pagada, el monto y si su plan de pagos ya fue completado o sigue en progreso.

### 4.6. Módulo de Auditoría (`modules/auditoria`)
- Todos los servicios de escritura (`UsuarioService`, `ProductoService`, `CompraService`, `VentaService`, `PagoService`) invocan a `AuditoriaService.registrarAccion(accion, datosNuevos, usuario)`.
- Acciones registradas automáticamente:
  - `CREAR_USUARIO`, `MODIFICAR_USUARIO`, `DESACTIVAR_USUARIO`
  - `CREAR_PRODUCTO`, `MODIFICAR_PRODUCTO`
  - `SOLICITAR_COMPRA`, `CONTRA_OFERTA_COMPRA`, `APROBAR_SOLICITUD_COMPRA`, `RECHAZAR_SOLICITUD_COMPRA`
  - `PEDIDO_VENTA`, `SOLICITUD_PAGO_CUOTA`
- **Consulta con Filtros (`LIST[auditoria:...];`):** Permite filtrar dinámicamente por `accion`, rango de fechas (`desde`, `hasta` en formato `yyyy-MM-dd` o `yyyy-MM-ddTHH:mm:ss`) y `email_usuario`.

### 4.7. Módulo de Reportes (`modules/reportes`)
Permite generar reportes ejecutivos y operativos mediante `LIST[reporte];` o `LIST[reporte:tipo=...];`:
- `general` (por defecto): Consolida en una sola tabla los indicadores de ventas, compras, inventario, usuarios y productos.
- `ventas`: Cantidad de ventas y monto total vendido en BOB (acepta filtros opcionales `desde=yyyy-MM-dd` y `hasta=yyyy-MM-dd`).
- `compras`: Cantidad de compras y monto total agrupados por estado (`SOLICITUD`, `CONTRA_OFERTA`, `APROBADO`, `RECHAZADO`).
- `inventario`: Stock disponible sumado por cada producto en inventario.
- `usuarios`: Conteo total de Clientes, Proveedores y Propietarios.
- `productos`: Cantidad de productos registrados y suma total de `stockActual`.
- `mas_vendidos`: Top 20 de productos con mayor cantidad de unidades vendidas (`ORDER BY SUM(d.cantidad) DESC`).
- `stock_minimo`: Productos cuyo `stockActual` es menor o igual a un umbral (por defecto `10`, configurable con `umbral=N`).
- `por_vencer`: Lotes de productos cuya fecha de vencimiento está entre hoy y los próximos $N$ días (por defecto `30` días, configurable con `dias=N`).
- `valor_inventario`: Valor monetario total del inventario disponible (`SUM(cantidadDisponible * costoUnitarioLote)`) en BOB y número de productos distintos con stock.

---

## 5. Modelo de Datos y Persistencia (PostgreSQL + Hibernate)

### 5.1. Características Técnicas de Persistencia
1. **Auditoría de Tiempos (`BaseEntity.java`):** Todas las 14 entidades extienden `BaseEntity` (`@MappedSuperclass`), heredando:
   - `id` (`BIGSERIAL` / `GenerationType.IDENTITY`)
   - `created_at` (asignado automáticamente en `@PrePersist`)
   - `updated_at` (actualizado automáticamente en `@PrePersist` y `@PreUpdate`)
   - `deleted_at` (usado para borrado lógico)
2. **Borrado Lógico Transparente (Soft Delete):** Todas las entidades tienen las anotaciones de Hibernate:
   - `@SQLDelete(sql = "UPDATE <tabla> SET deleted_at = CURRENT_TIMESTAMP WHERE ...")`
   - `@SQLRestriction("deleted_at IS NULL")`
   Esto garantiza que ninguna fila se borre físicamente de la base de datos y que las consultas JPQL excluyan automáticamente los registros eliminados.
3. **Herencia `JOINED` para Usuarios:** La entidad abstracta `Usuario` usa `@Inheritance(strategy = InheritanceType.JOINED)`. Los campos comunes (`ci_nit`, `nombre`, `email`, `direccion`, `telefono`) residen en la tabla `usuario`, mientras que las tablas hijas (`cliente`, `proveedor`, `propietario`) se unen por clave primaria/foránea `@PrimaryKeyJoinColumn(name = "id_usuario")`.

### 5.2. Diagrama Entidad-Relación (14 Tablas)

```mermaid
erDiagram
    USUARIO ||--o| CLIENTE : "Inheritance JOINED (id_usuario)"
    USUARIO ||--o| PROVEEDOR : "Inheritance JOINED (id_usuario)"
    USUARIO ||--o| PROPIETARIO : "Inheritance JOINED (id_usuario)"
    USUARIO ||--o{ AUDITORIA : "registra (id_usuario)"

    PROPIETARIO ||--o{ COMPRA : "solicita (id_propietario)"
    PROVEEDOR ||--o{ COMPRA : "atiende (id_proveedor)"
    COMPRA ||--|{ DETALLE_COMPRA : "contiene (id_compra)"
    PRODUCTO ||--o{ DETALLE_COMPRA : "referencia (id_producto)"

    PRODUCTO ||--o{ INVENTARIO : "almacena (id_producto)"
    LOTE ||--o{ INVENTARIO : "pertenece a (id_lote)"

    CLIENTE ||--o{ VENTA : "realiza (id_cliente)"
    PROPIETARIO ||--o{ VENTA : "supervisa (id_propietario)"
    VENTA ||--|{ VENTA_DETALLE : "incluye (id_venta)"
    INVENTARIO ||--o{ VENTA_DETALLE : "descuenta de (id_inventario)"

    VENTA ||--|| PLAN_PAGO : "genera (id_venta)"
    PLAN_PAGO ||--|{ CUOTA : "divide en (id_plan_pago)"

    USUARIO {
        Long id PK
        String ci_nit UK
        String nombre
        String email
        String direccion
        String telefono
        LocalDateTime created_at
        LocalDateTime updated_at
        LocalDateTime deleted_at
    }
    CLIENTE {
        Long id_usuario PK, FK
        Double linea_credito
        String nit_facturacion
        Double saldo_actual
    }
    PROVEEDOR {
        Long id_usuario PK, FK
        String empresa
    }
    PROPIETARIO {
        Long id_usuario PK, FK
        String login UK
        String password
    }
    PRODUCTO {
        Long id PK
        String nombre_comercial
        Integer stock_actual
    }
    LOTE {
        Long id PK
        String codigo_lote UK
        LocalDate fecha_ingreso
        LocalDate fecha_vencimiento
    }
    INVENTARIO {
        Long id PK
        Long id_producto FK
        Long id_lote FK
        Integer cantidad_disponible
        Double costo_unitario_lote
    }
    COMPRA {
        Long id PK
        Long id_propietario FK
        Long id_proveedor FK
        String estado
        LocalDate fecha_emision
        Double monto_total
        String observaciones
    }
    DETALLE_COMPRA {
        Long id PK
        Long id_compra FK
        Long id_producto FK
        Integer cantidad
        Double precio_unitario
        Double subtotal
    }
    VENTA {
        Long id PK
        Long id_cliente FK
        Long id_propietario FK
        String estado_venta
        LocalDate fecha
        Double total
    }
    VENTA_DETALLE {
        Long id PK
        Long id_venta FK
        Long id_inventario FK
        Integer cantidad
        Double precio_unitario
        Double subtotal
    }
    PLAN_PAGO {
        Long id PK
        Long id_venta FK, UK
        String estado_plan
        String tipo_pago
    }
    CUOTA {
        Long id PK
        Long id_plan_pago FK
        Integer nro_cuota
        Double monto
        LocalDate fecha_vencimiento
        String estado_cuota
        String id_transaccion_pago_facil
    }
    AUDITORIA {
        Long id PK
        Long id_usuario FK
        String accion
        String datos_anteriores
        String datos_nuevos
        LocalDateTime fecha_hora
    }
```

### 5.3. Herramientas CLI de Base de Datos y Seeders (`shared/infra/db/seeders`)
La clase `DatabaseCli` provee dos utilidades por línea de comandos:
- **`reset --confirm` (`DatabaseResetter.java`):** Ejecuta `DROP SCHEMA public CASCADE; CREATE SCHEMA public;` mediante JDBC directo para limpiar completamente la base de datos de pruebas.
- **`seed` (`DataSeeder.java`):** Inicializa Hibernate (creando las tablas) y ejecuta en orden los **7 seeders** (solo si cada tabla está vacía):
  1. `ClienteSeeder`: Inserta 5 clientes de prueba (`Juan Perez`, `Maria Lopez`, `Carlos Rodriguez`, `Ana Martinez`, `Luis Hernandez`).
  2. `PropietarioSeeder`: Inserta el propietario administrador (`Matias Franco Ramos Limachi`, correo `diufram007@gmail.com`, login `matias.admin`).
  3. `ProveedorSeeder`: Inserta 3 proveedores farmacéuticos (`FarmaBol SRL`, `Laboratorios Vida SA`, `MedPlus Importaciones`).
  4. `ProductoSeeder`: Inserta 7 medicamentos (`Paracetamol 500mg`, `Ibuprofeno 400mg`, `Amoxicilina 250mg`, `Vitamina C 1000mg`, `Aspirina 500mg`, `Suero Oral 500ml`, `Omeprazol 20mg`), incluyendo productos con bajo stock para probar las alertas de `stock_minimo`.
  5. `LoteSeeder`: Inserta 7 lotes (`LOTE-001` a `LOTE-007`) con distintas fechas de vencimiento (incluyendo lotes que vencen en 20 y 45 días para probar el reporte `por_vencer`).
  6. `InventarioSeeder`: Relaciona los 7 productos con los 7 lotes asignando cantidades y costos unitarios por lote.
  7. `CompraSeeder`: Crea 4 compras de ejemplo en los estados `SOLICITUD`, `CONTRA_OFERTA`, `APROBADO` y `RECHAZADO`.

---

## 6. Librerías, Dependencias y Plugins (`pom.xml`)

El proyecto utiliza **Maven** y tiene como padre `spring-boot-starter-parent` versión `3.2.5`. A continuación se detalla cada dependencia declarada en el `pom.xml`, su versión y su uso real en el proyecto:

| Grupo / Artefacto | Versión | Propósito y Dónde se Usa en el Proyecto |
| :--- | :--- | :--- |
| `org.springframework.boot:spring-boot-starter-web` | `3.2.5` (Parent) | Levanta el servidor HTTP Tomcat embebido en `Main.java` y provee las anotaciones `@RestController`, `@PostMapping`, `@RequestBody`, `@CrossOrigin` y `ResponseEntity` utilizadas en `CallbackController.java` para recibir el webhook de PagoFácil. |
| `org.hibernate.orm:hibernate-core` | `6.5.2.Final` | Motor ORM principal. Gestiona el mapeo objeto-relacional de las 14 entidades, la creación/actualización automática de tablas (`hbm2ddl.auto=update`), consultas JPQL y anotaciones como `@SQLDelete` y `@SQLRestriction`. |
| `org.hibernate.orm:hibernate-hikaricp` | `6.5.2.Final` | Integración del pool de conexiones de alto rendimiento **HikariCP** con Hibernate (configurado en `HibernateUtil` y `persistence.xml` con `minimumIdle=1` y `maximumPoolSize=5`). |
| `jakarta.persistence:jakarta.persistence-api` | `3.2.0` | API estándar de Jakarta Persistence (`EntityManager`, `EntityManagerFactory`, `@Entity`, `@Table`, `@Column`, `@ManyToOne`, `@OneToMany`, `@Inheritance`, etc.). |
| `org.postgresql:postgresql` | `42.7.2` (`all`) | Driver JDBC oficial para conectarse a la base de datos **PostgreSQL** tanto desde Hibernate como desde `DatabaseResetter`. |
| `com.sun.mail:javax.mail` | `1.6.2` | Librería JavaMail utilizada en `HiloPOPServer.java` para conectarse al servidor **POP3**, abrir la carpeta `INBOX`, leer mensajes `text/plain` o `multipart/*` y marcarlos como eliminados (`Flags.Flag.DELETED`). |
| `io.github.cdimascio:dotenv-java` | `3.0.0` | Carga variables de entorno desde el archivo `.env` en `HibernateUtil`, `MailCredentials`, `DatabaseResetter`, `LoggingConfigurator` y `PagoFacilService`. |
| `com.squareup.okhttp3:okhttp` | `4.12.0` | Cliente HTTP utilizado en `PagoFacilService.java` para consumir los endpoints REST `/login` y `/generate-qr` de la pasarela **PagoFácil**. |
| `org.json:json` | `20240303` | Utilizada en `PagoFacilService.java` (`JSONObject`, `JSONArray`) para construir el payload JSON de generación de QR y parsear las respuestas de PagoFácil. |
| `net.minidev:json-smart` | `2.5.1` | Librería ligera de procesamiento JSON incluida en el `pom.xml` como soporte adicional de serialización JSON. |
| `org.jfree:jfreechart` y `org.knowm.xchart:xchart` | `1.5.3` / `3.8.0` | Librerías para generación de gráficos estadísticos en Java. *Nota: Están declaradas en el `pom.xml` para soporte de reportes gráficos, aunque actualmente los reportes se envían como tablas HTML.* |
| `org.slf4j:slf4j-nop` | `1.7.36` | Enlace SLF4J "No-Operation" para descartar logs internos de librerías de terceros que usan SLF4J y mantener la consola controlada únicamente por `AppLogger`. |

### Plugins de Construcción (`build` en `pom.xml`)
1. **`spring-boot-maven-plugin`:** Permite ejecutar y empaquetar aplicaciones Spring Boot.
2. **`maven-shade-plugin` (`3.6.0`):** Configurado en la fase `package` para generar un **Uber-JAR / Fat-JAR ejecutable** (`target/tecnoweb-correo-1.0-SNAPSHOT.jar`) cuyo `Main-Class` en el `MANIFEST.MF` es `com.tecnoweb.correo.Main`, excluyendo firmas digitales (`META-INF/*.SF`, `*.DSA`, `*.RSA`) para evitar errores de `SecurityException` al ejecutar el JAR.

---

## 7. Configuración, Variables de Entorno y Despliegue

### 7.1. Variables de Entorno (`.env`)
El archivo `.env` en la raíz del proyecto configura todos los servicios externos:

```env
# Servidor de Correo (POP3 para lectura y SMTP para envío)
MAIL_HOST=mail.tecnoweb.org.bo
MAIL_EMAIL=grupoXX@tecnoweb.org.bo
MAIL_USER=grupoXX
MAIL_PASS=tu_password
MAIL_PORT_POP3=110
MAIL_PORT_SMTP=25
MAIL_SMTP_AUTH=false

# Base de Datos PostgreSQL
DB_HOST=localhost
DB_PORT=5432
DB_USER=postgres
DB_PASS=postgres
DB_DATABASE=sanamed_db

# Configuración de Logs y Hibernate
HIBERNATE_LOG_LEVEL=WARNING
HIBERNATE_SHOW_SQL=false
HIBERNATE_FORMAT_SQL=false
APP_LOG_FORMAT=maven
APP_LOG_LEVEL=INFO
APP_LOG_COLORS=true

# Pasarela de Pagos PagoFácil (QR Master API)
URL_PAGO_FASIL=https://serviciopagofacil.com/ApiServicios/
URL_CALLBACK=https://mail.tecnoweb.org.bo/callback/pagofacil
TC_TOKEN_SECRET=tu_token_secret_aqui
TC_TOKEN_SERVICE=tu_token_service_aqui
```

### 7.2. Base de Datos con Docker (`docker-compose.yaml`)
El proyecto incluye un archivo `docker-compose.yaml` que levanta una instancia de **PostgreSQL 15.0** (`postgres_service`) leyendo automáticamente `DB_DATABASE`, `DB_USER`, `DB_PASS` y `DB_PORT` desde el archivo `.env` y persistiendo los datos en el volumen `postgres_data`.

```bash
docker compose up -d
```

### 7.3. Comandos Principales de Ejecución
- **Resetear la base de datos (borra esquema `public`):**
  ```bash
  ./mvnw exec:java -Dexec.mainClass="com.tecnoweb.correo.shared.infra.db.DatabaseCli" -Dexec.args="reset --confirm"
  ```
- **Ejecutar los Seeders (crea tablas e inserta datos iniciales):**
  ```bash
  ./mvnw exec:java -Dexec.mainClass="com.tecnoweb.correo.shared.infra.db.DatabaseCli" -Dexec.args="seed"
  ```
- **Iniciar el sistema completo (Spring Boot + Hilo POP3):**
  ```bash
  ./mvnw exec:java
  ```
- **Enviar un correo de prueba con QR de PagoFácil:**
  ```bash
  ./mvnw exec:java -Dexec.args="--test-email destinatario@ejemplo.com"
  ```

---

## 8. Referencia Rápida de Comandos por Correo Electrónico

Todos los comandos pueden enviarse en el **Asunto** o en el **Cuerpo** del correo desde una dirección de email previamente registrada en la tabla `usuario`:

| Módulo | Comando | Parámetros Obligatorios / Opcionales | Descripción |
| :--- | :--- | :--- | :--- |
| **Ayuda** | `HELP[];` | Ninguno | Envía un correo HTML con la guía completa de comandos. |
| **Usuario** | `LIST[usuario];` | Ninguno | Lista todos los clientes y proveedores activos. |
| **Usuario** | `INSERT[usuario:...];` | Comunes: `tipo` (`cliente`\|`proveedor`), `nombre`, `email`, `ci_nit`, `direccion`, `telefono`.<br/>Si `cliente`: `nit_facturacion` (opc: `linea_credito`, `saldo_actual`).<br/>Si `proveedor`: `empresa`. | Registra un nuevo cliente o proveedor en el sistema. |
| **Usuario** | `UPDATE[usuario:...];` | `id` + campos a modificar (`nombre`, `email`, `ci_nit`, `direccion`, `telefono`, `nit_facturacion`, `linea_credito`, `saldo_actual`, `empresa`). | Modifica los datos de un cliente o proveedor existente. |
| **Usuario** | `DELETE[usuario:id=1];` | `id` | Desactiva lógicamente (Soft Delete) un cliente o proveedor. |
| **Proveedor** | `LIST[proveedor];` | Ninguno | Lista todos los proveedores activos. |
| **Producto** | `LIST[producto];` | Ninguno | Lista el catálogo de productos y su `stock_actual`. |
| **Producto** | `INSERT[producto:...];` | `nombre_comercial` (opc: `stock_actual`). | Crea un nuevo producto validando que el nombre sea único. |
| **Producto** | `UPDATE[producto:...];` | `id` (opc: `nombre_comercial`, `stock_actual`). | Actualiza el nombre comercial o el stock de un producto. |
| **Compra** | `LIST[compra];` | Opcional: `id` (`LIST[compra:id=1];`). | Lista todas las compras a proveedores o el detalle de una compra. |
| **Compra** | `INSERT[compra:...];` | `proveedor_id`, `producto_id`, `cantidad`, `precio_unitario` (opc: `observaciones`). | Crea una solicitud de compra a un proveedor en estado `SOLICITUD`. |
| **Compra** | `UPDATE[compra:...];` | `id`, `estado=CONTRA_OFERTA` (opc: `cantidad`, `precio_unitario`, `observaciones`, `proveedor_id`). | Registra una contra-oferta del proveedor y recalcula montos. |
| **Compra** | `UPDATE[compra:...];` | `id`, `estado=APROBADO` o `estado=RECHAZADO` (opc: `proveedor_id`). | Aprueba o rechaza una solicitud/contra-oferta de compra. |
| **Inventario** | `LIST[compra_pendiente];` | Ninguno | Lista compras en estado `SOLICITUD` o `CONTRA_OFERTA`. |
| **Venta** | `LIST[venta];` | Opcional: `id` (`LIST[venta:id=1];`). | Lista las ventas realizadas y sus detalles. |
| **Venta** | `INSERT[venta:...];` | `producto_id`, `cantidad`, `tipo_pago` (`CONTADO`\|`CREDITO`). Si es `CREDITO`: `cuotas`. | Reserva stock (FEFO), crea plan de pagos, genera QR en PagoFácil y lo envía por correo. |
| **Pago** | `INSERT[pago:cuota_id=1];` | `cuota_id` | Genera un nuevo QR de PagoFácil para pagar una cuota pendiente y lo envía por correo. |
| **Auditoría** | `LIST[auditoria];` | Opcionales: `accion`, `desde`, `hasta`, `email_usuario`. | Consulta la bitácora de auditoría con filtros combinables. |
| **Reporte** | `LIST[reporte];` | Opcional: `tipo` (`general`, `ventas`, `compras`, `inventario`, `usuarios`, `productos`, `mas_vendidos`, `stock_minimo`, `por_vencer`, `valor_inventario`), `desde`, `hasta`, `umbral`, `dias`. | Genera reportes consolidados o específicos en formato tabla HTML. |
