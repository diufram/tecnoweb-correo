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

Cargar las semillas (roles, usuarios director, docente y estudiante, categorias de problemas de Moodle, prioridades URGENTE/ALTA/MEDIA/BAJA y FAQ; solo inserta lo que falta):

```bash
./mvnw compile exec:java -Dexec.mainClass="com.tecnoweb.correo.core.database.ConsolaBd" -Dexec.args="seed"
```

## Comandos por email

Se envian en el **Asunto** del correo.

| Caso de uso | Comando |
|---|---|
| Global | `HELP[]` |
| CU1 Usuarios | `REGISTRAR_SOLICITANTE[rol_codigo="EST", ci="1234567", nombre="Ana", apellido="Rojas", contrasenia="secreta"]` |
| CU1 Usuarios | `REGISTRAR_TECNICO[ci="7654321", nombre="Luis", apellido="Paz", correo="luis@correo.com", contrasenia="secreta"]` |
| CU1 Usuarios | `LISTAR_USUARIO[]` |
| CU1 Usuarios | `MOSTRAR_USUARIO[ci="1234567"]` |
| CU1 Usuarios | `ACTUALIZAR_USUARIO[ci="1234567", apellido="Rojas Pérez"]` |
| CU1 Usuarios | `DESACTIVAR_USUARIO[ci="1234567"]` |
| CU1 Usuarios | `LISTAR_ROL[]` |

Los parámetros se escriben `clave=valor`; los opcionales se omiten. La sintaxis completa y los tipos están en `docs/comandos_globales.md`. Los demás casos de uso se agregan a medida que se implementan.
