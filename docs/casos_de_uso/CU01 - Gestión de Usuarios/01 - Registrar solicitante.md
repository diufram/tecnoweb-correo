# 01 · Registrar solicitante

| Campo | Valor |
|---|---|
| Caso de uso | CU01 · Gestión de Usuarios |
| Comando | `REGISTRAR_SOLICITANTE[rol_id, nombre, apellido, contrasenia]` |
| Acceso | Público |
| Actores | Visitante |

> Diagrama de secuencia: [REGISTRAR_SOLICITANTE](<../../diagramas_secuencia/CU01 - Gestión de Usuarios/REGISTRAR_SOLICITANTE.md>)

## Precondiciones

- Ninguna: cualquier remitente puede ejecutarlo, esté registrado o no. Se usa cuando el visitante quiere crear un ticket y no tiene cuenta.

## Pasos

1. El visitante envía el correo con el comando en el Asunto.
2. El sistema valida los campos.
3. Comprueba que el `rol_id` sea Docente (3) o Estudiante (4).
4. Comprueba que el correo del remitente no esté registrado.
5. Crea el usuario activo con el correo desde el que escribió.
6. Responde con el usuario creado.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `rol_id` | Obligatorio, número entero mayor que 0; solo Docente (3) o Estudiante (4) | El rol <rol_id> no es válido. Solo puedes registrarte como DOCENTE (3) o ESTUDIANTE (4). |
| `nombre` | Obligatorio, texto de 2 a 50 caracteres | El campo 'nombre' debe tener entre 2 y 50 caracteres. |
| `apellido` | Obligatorio, texto de 2 a 50 caracteres | El campo 'apellido' debe tener entre 2 y 50 caracteres. |
| `contrasenia` | Obligatoria, texto de 6 a 50 caracteres | El campo 'contrasenia' debe tener entre 6 y 50 caracteres. |
| correo | Es el del remitente: no se envía en el comando; no puede estar ya registrado | El correo '<correo>' ya está registrado. |

## Respuesta

Título **Solicitante Registrado**. Tabla con las columnas `Id`, `Nombre`, `Apellido`, `Correo`, `Rol`, `Activo`. Nunca incluye la contraseña.

## Errores

| Caso | Mensaje |
|---|---|
| Campo faltante o con tipo incorrecto | Mensajes de *Validaciones* |
| El correo ya está registrado | El correo '<correo>' ya está registrado. |

## Criterios de aceptación

- [ ] Se crea la cuenta con rol Docente o Estudiante, activa.
- [ ] Se rechazan los roles Técnico y Director.
- [ ] Se rechaza un correo ya registrado.
- [ ] El correo de la cuenta es el del remitente.
- [ ] La contraseña nunca se devuelve.
