# TecnoWeb Correo - Mesa de Ayuda

Sistema de tickets de soporte controlado por comandos via email.
Recibe correos (POP3), interpreta el comando del **asunto** y responde en HTML (SMTP).

## Requisitos

- Java 21
- PostgreSQL
- Servidor de correo con POP3/SMTP

## Configuracion

Copia `.env.example` a `.env` y completa los valores (ver comentarios en el archivo).
Opcional: `SEED_ADMIN_EMAIL` define el correo del usuario `DIRECTOR` inicial y `SEED_CONTRASENIA` la contrasenia de los usuarios sembrados.

## Ejecucion

Ejecutar (compilar primero: `exec:java` solo no copia los recursos, como los scripts de `db/migration`):

```bash
./mvnw compile exec:java
```

Migrar la base de datos (aplica con Flyway los scripts de `src/main/resources/db/migration`; no borra datos):

```bash
./mvnw compile exec:java -Dexec.mainClass="com.tecnoweb.correo.core.database.ConsolaBd" -Dexec.args="migrar"
```

Resetear la base de datos (borra y recrea el esquema `public`; destructivo, solo pruebas):

```bash
./mvnw compile exec:java -Dexec.mainClass="com.tecnoweb.correo.core.database.ConsolaBd" -Dexec.args="reset --confirm"
```

Cargar las semillas (roles, usuarios director, docente y estudiante, categorias y FAQ; solo inserta lo que falta):

```bash
./mvnw compile exec:java -Dexec.mainClass="com.tecnoweb.correo.core.database.ConsolaBd" -Dexec.args="seed"
```

## Comandos por email

Se envian en el **Asunto** del correo.

| Caso de uso | Comando |
|---|---|
| Global | `AYUDA[*]` |
| CU1 Usuarios | `REGISTRAR_SOLICITANTE[4, "Ana", "Rojas", "secreta"]` |
| CU1 Usuarios | `REGISTRAR_TECNICO["Luis", "Paz", "luis@correo.com", "secreta"]` |
| CU1 Usuarios | `LISTAR_USUARIO[*]` |
| CU1 Usuarios | `MOSTRAR_USUARIO[3]` |
| CU1 Usuarios | `ACTUALIZAR_USUARIO[3, , "Rojas Perez"]` |
| CU1 Usuarios | `DESACTIVAR_USUARIO[3]` |
| CU1 Usuarios | `LISTAR_ROL[*]` |
| CU3 FAQ | `LISTAR_FAQ[*]` |
| CU3 FAQ | `MOSTRAR_FAQ[1]` |
| CU3 FAQ | `REGISTRAR_FAQ["Olvidé mi contraseña", "Pulsa Olvidé mi contraseña e ingresa tu correo."]` |
| CU3 FAQ | `ACTUALIZAR_FAQ[1, , "Texto nuevo de la respuesta"]` |
| CU3 FAQ | `DESACTIVAR_FAQ[1]` |
| CU3 Categorías | `LISTAR_CATEGORIA[*]` |
| CU3 Categorías | `MOSTRAR_CATEGORIA[1]` |
| CU3 Categorías | `REGISTRAR_CATEGORIA["Acceso y Cuentas", "Problemas de inicio de sesión"]` |
| CU3 Categorías | `ACTUALIZAR_CATEGORIA[1, , "Cuenta bloqueada o contraseña"]` |
| CU3 Categorías | `DESACTIVAR_CATEGORIA[1]` |
| CU4 Tickets | `CREAR_TICKET[15, "No puedo entrar a Moodle", "Ya probé cambiar la contraseña y sigue igual"]` |
| CU4 Tickets | `ASIGNAR_TICKET[7, 4]` |
| CU4 Tickets | `RESPONDER_TICKET[7, "Probamos con tu usuario, ¿puedes intentar de nuevo?"]` |
| CU4 Tickets | `CLASIFICAR_TICKET[7, 1]` |
| CU4 Tickets | `RESOLVER_TICKET[7]` |
| CU4 Tickets | `CERRAR_TICKET[7]` |
| CU5 Notificaciones | `LISTAR_NOTIFICACION[*]` |
| CU6 Consultas | `LISTAR_TICKET[*]` |
| CU6 Consultas | `LISTAR_TICKET["pendiente", 1]` |
| CU6 Consultas | `MOSTRAR_TICKET[7]` |
| CU6 Auditoría | `LISTAR_CONVERSACION[*]` |
| CU6 Auditoría | `MOSTRAR_CONVERSACION[15]` |
| CU7 Indicadores | `CALCULAR_FRT[*]` |
| CU7 Indicadores | `CALCULAR_FRT["2026-11-01", "2026-11-30"]` |
| CU7 Indicadores | `CALCULAR_MTTR[*]` |
| CU8 Reportes | `REPORTE_TICKET[*]` |
| CU8 Reportes | `REPORTE_TICKET["tecnico", "2026-11-01", "2026-11-30"]` |
| CU8 Reportes | `REPORTE_BOT[*]` |
