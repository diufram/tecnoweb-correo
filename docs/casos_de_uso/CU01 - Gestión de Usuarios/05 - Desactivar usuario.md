# 05 · Desactivar usuario

| Campo | Valor |
|---|---|
| Caso de uso | CU01 · Gestión de Usuarios |
| Comando | `DELETE_USUARIO[ci="8812345"]` |
| Acceso | Director |
| Actores | Director |

## Parámetros

| Parámetro | Tipo | Obligatorio | Regla | Mensaje |
|---|---|---|---|---|
| `ci` | string | Sí | De 5 a 20 caracteres | El campo 'ci' debe tener entre 5 y 20 caracteres. |

## Precondiciones

- El remitente es un usuario activo con rol `DIRECTOR`.

## Pasos

1. El Director envía el correo con el comando en el asunto.
2. El sistema verifica el remitente y valida el parámetro.
3. Busca el usuario.
4. Comprueba las reglas de negocio (abajo).
5. Pone `activo = FALSE`; nunca borra la fila.
6. Responde con el usuario desactivado.

## Reglas de negocio

- Es un borrado lógico: el usuario sigue visible en los tickets y registros antiguos.
- Un director no puede desactivarse a sí mismo ni dejar el sistema sin ningún director activo.
- Un técnico con tickets abiertos no se puede desactivar: son los tickets con `tecnico_asignado_ci` igual a su CI y estado distinto de `RESUELTO` y `CERRADO`. La respuesta lista sus códigos para reasignarlos antes.

## Respuesta

Título **Usuario Desactivado**, con el nombre, el apellido y el correo del usuario. Nunca incluye la contraseña.

## Errores

| Código | Caso | Mensaje |
|---|---|---|
| E03 | Falta el `ci` | El campo 'ci' es obligatorio. |
| E04 | `ci` con tipo o longitud incorrectos | Mensaje de *Parámetros* |
| E05 | Parámetro que el comando no define | El parámetro '<clave>' no existe en el comando DELETE_USUARIO. Parámetros disponibles: ci. |
| E06 | Remitente sin permiso | No tienes permiso para ejecutar este comando. |
| E07 | El `ci` no existe | No existe un usuario con CI <ci>. |
| E08 | El director intenta desactivarse o dejaría al sistema sin director activo | El sistema debe conservar al menos un director activo. |
| E08 | Técnico con tickets abiertos | El técnico tiene tickets abiertos: <códigos>. Reasígnalos antes de desactivarlo. |

## Criterios de aceptación

- [ ] El usuario queda con `activo = FALSE` y la fila se conserva.
- [ ] No se puede desactivar a un técnico con tickets abiertos.
- [ ] No se puede dejar al sistema sin director activo.
- [ ] Solo el Director puede ejecutarlo.

## Ejemplos

```text
DELETE_USUARIO[ci="8812345"]
```
