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
| CU1 Usuarios | `LIST_USUARIO[rol_codigo="TEC", activo=true, categoria_id=2, prioridad_codigo="ALTA", buscar="ana", pagina=1, limite=20]` |
| CU1 Usuarios | `VIEW_USUARIO[ci="8812345"]` |
| CU1 Usuarios | `INSERT_USUARIO[ci="8812345", nombre="Ana", apellido="Pérez", correo="ana@uagrm.edu.bo", rol_codigo="TEC", categoria_ids=[1,2,5], prioridad_codigos=["ALTA","MEDIA"]]` |
| CU1 Usuarios | `UPDATE_USUARIO[ci="8812345", nombre="Ana", apellido="Pérez", correo="ana@uagrm.edu.bo", rol_codigo="TEC", activo=true, categoria_ids=[1,2,3], prioridad_codigos=["ALTA"]]` |
| CU1 Usuarios | `DELETE_USUARIO[ci="8812345"]` |
| CU1 Usuarios | `LIST_ROL[]` |
| CU2 Chat con el bot | `CREATE_INTERACCION[mensaje="No puedo subir mi tarea en Cálculo"]` |
| CU2 Chat con el bot | `CREATE_INTERACCION[mensaje=@cuerpo]` (el mensaje va en el cuerpo del correo) |
| CU2 Chat con el bot | `VIEW_INTERACCION[]` |

### CU1 Usuarios: parámetros

En `HELP[]` los parámetros opcionales llevan `?` (por ejemplo, `rol?:string`); el `?` solo es notación de la ayuda, no se escribe en el comando. Los demás son obligatorios. En los ejemplos de arriba se muestran todos los opcionales; se pueden omitir.

| Comando | Obligatorios | Opcionales | Rol |
|---|---|---|---|
| `LIST_USUARIO` | — | `rol_codigo:string`, `activo:boolean`, `categoria_id:int`, `prioridad_codigo:string`, `buscar:string`, `pagina:int`, `limite:int` | DIRECTOR |
| `VIEW_USUARIO` | `ci:string` | — | DIRECTOR; TECNICO solo su propio `ci` |
| `INSERT_USUARIO` | `ci:string`, `nombre:string`, `apellido:string`, `correo:string`, `rol_codigo:string` | `categoria_ids:List<int>`, `prioridad_codigos:List<string>` | DIRECTOR |
| `UPDATE_USUARIO` | `ci:string` | `nombre:string`, `apellido:string`, `correo:string`, `rol_codigo:string`, `activo:boolean`, `categoria_ids:List<int>`, `prioridad_codigos:List<string>` | DIRECTOR |
| `DELETE_USUARIO` | `ci:string` | — | DIRECTOR |
| `LIST_ROL` | — | — | DIRECTOR |

`rol_codigo` es el código del rol: `DIR`, `TEC`, `DOC`, `EST` o `VIS` (usa `LIST_ROL[]` para verlos). Las categorías y prioridades solo se asignan a roles internos (`es_interno = true`: DIRECTOR y TECNICO); con un rol externo se rechazan.

### CU2 Chat con el bot: parámetros

Solo los usan los solicitantes (roles externos: DOCENTE, ESTUDIANTE y VISITANTE); DIRECTOR y TECNICO reciben error de permiso. El sistema identifica al solicitante por el correo desde el que escribe.

| Comando | Obligatorios | Opcionales | Qué hace |
|---|---|---|---|
| `CREATE_INTERACCION` | `mensaje:string` | — | Envía el mensaje al asistente y responde con su contestación. Continúa la última conversación abierta o abre una nueva. Si el mensaje trae un cierre ("gracias", "ya funcionó"…) y ninguna queja, la conversación pasa a `RESUELTO`. |
| `VIEW_INTERACCION` | — | — | Muestra la última conversación con su estado y todos sus mensajes. |

Las respuestas del asistente las genera Groq (`GROQ_API_KEY`) con las preguntas frecuentes activas y se guardan en la conversación. Una conversación sin respuesta del solicitante durante 2 horas pasa sola a `RESUELTO`, sin enviar correo.

Los parámetros se escriben `clave=valor`; los opcionales se omiten. La sintaxis completa y los tipos están en `docs/comandos_globales.md`. Los demás casos de uso se agregan a medida que se implementan.
