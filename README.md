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

Ejecutar (compilar primero: `exec:java` solo no copia `persistence.xml`):

```bash
./mvnw compile exec:java
```

Migrar la base de datos (crea o actualiza las tablas a partir de los modelos; no borra datos):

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
| CU1 Usuarios | `REGISTRAR_SOLICITANTE[rol="ESTUDIANTE", nombre="Ana", apellido="Rojas", contrasenia="secreta"]` |
| CU1 Usuarios | `REGISTRAR_TECNICO[nombre="Luis", apellido="Paz", correo="luis@correo.com", contrasenia="secreta"]` |
| CU1 Usuarios | `LISTAR_USUARIO[*]` |
| CU1 Usuarios | `LISTAR_USUARIO[rol="DOCENTE", activo=true]` |
| CU1 Usuarios | `MOSTRAR_USUARIO[id=3]` |
| CU1 Usuarios | `ACTUALIZAR_USUARIO[id=3, apellido="Rojas Perez"]` |
| CU1 Usuarios | `DESACTIVAR_USUARIO[id=3]` |
| CU1 Usuarios | `LISTAR_ROL[*]` |
