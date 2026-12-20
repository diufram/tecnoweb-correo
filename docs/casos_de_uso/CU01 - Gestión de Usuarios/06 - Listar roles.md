# 06 · Listar roles

| Campo | Valor |
|---|---|
| Caso de uso | CU01 · Gestión de Usuarios |
| Comando | `LIST_ROL[]` |
| Acceso | Director |
| Actores | Director |

## Parámetros

Ninguno. Enviar cualquier parámetro es un error.

## Precondiciones

- El remitente es un usuario activo con rol `DIRECTOR`.

## Pasos

1. El Director envía el correo con el comando en el asunto.
2. El sistema verifica el remitente.
3. Consulta los roles asignables y los ordena por código (`codigo`, la llave de la tabla).
4. Responde con la tabla de roles.

## Reglas de negocio

- Los roles que se asignan a un usuario son cuatro y fijos: `DIR` (DIRECTOR), `TEC` (TECNICO), `DOC` (DOCENTE) y `EST` (ESTUDIANTE). El visitante no es un usuario: no se guarda en la base de datos y no tiene rol asignable. Ningún comando crea, modifica ni desactiva roles.
- Los comandos de usuario reciben el rol por su código (`rol_codigo`), que es la llave de la tabla `rol`.

## Respuesta

Título **Roles**. Tabla con las columnas `Código`, `Nombre`, `Descripción` e `Interno` (`true` para `DIR` y `TEC`, que son los que gestionan el sistema).

## Errores

| Código | Caso | Mensaje |
|---|---|---|
| E05 | Se envía algún parámetro | El comando LIST_ROL no recibe parámetros. |
| E06 | Remitente sin permiso | No tienes permiso para ejecutar este comando. |

## Criterios de aceptación

- [ ] Lista los cuatro roles asignables con su código, nombre, descripción y si son internos.
- [ ] Solo el Director puede ejecutarlo.

## Ejemplos

```text
LIST_ROL[]
```
